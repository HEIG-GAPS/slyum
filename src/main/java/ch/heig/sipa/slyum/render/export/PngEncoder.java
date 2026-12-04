package ch.heig.sipa.slyum.render.export;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * Encodes the pixels of a picture as a PNG file: true colour with alpha, 8 bits per channel, the resolution recorded.
 *
 * <p><b>Algorithm</b> (PNG specification, ISO/IEC 15948): the signature, then the chunks {@code IHDR} (size, colour
 * type 6, 8 bits, no interlace), {@code pHYs} (pixels per metre, from the resolution in dots per inch), {@code IDAT}
 * (the rows compressed with {@link Deflater}) and {@code IEND}, each one followed by the CRC-32 of its type and data.
 * Each row is filtered with the Paeth predictor (filter type 4), which predicts a byte from its left, upper and upper
 * left neighbours and compresses the flat areas of a diagram well. The rows are filtered and compressed one at a time,
 * so that only the compressed picture is held in memory besides the pixels.</p>
 *
 * <p>The pixels are given as {@code javafx.scene.image.PixelReader.getPixels} gives them with the format
 * {@code PixelFormat.getIntArgbInstance()}: one {@code int} per pixel, {@code 0xAARRGGBB} not premultiplied, row by
 * row from the top left.</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
public final class PngEncoder {

  /**
   * The eight bytes that start every PNG file (ISO/IEC 15948, §5.2), one character per byte in ISO-8859-1: the byte
   * {@code 0x89}, the letters {@code PNG}, CR LF, the byte {@code 0x1A} and LF.
   */
  private static final String MAGIC = "\u0089PNG\r\n\u001A\n";
  /** The number of bytes of a pixel: red, green, blue, alpha. */
  public static final int BYTES_PER_PIXEL = 4;
  /** The filter type of PNG that predicts with the Paeth predictor. */
  public static final int PAETH = 4;
  /** The number of inches per metre, to convert a resolution in dots per inch into pixels per metre. */
  private static final double INCHES_PER_METRE = 1 / 0.0254;
  /** The bit depth: 8 bits per channel. */
  private static final int BIT_DEPTH = 8;
  /** The colour type of PNG of true colour with alpha. */
  private static final int TRUE_COLOUR_ALPHA = 6;
  /** The size of the data of the chunk {@code IHDR}. */
  private static final int HEADER_SIZE = 13;
  /** The size of the data of the chunk {@code pHYs}. */
  private static final int PHYSICAL_SIZE = 9;
  /** The size of the length, of the type and of the CRC of a chunk together. */
  private static final int CHUNK_OVERHEAD = 12;
  /** The size of the buffer of compression. */
  private static final int BUFFER_SIZE = 8192;
  /** The number of bits of a channel. */
  private static final int CHANNEL_BITS = 8;
  /** The mask of a channel. */
  private static final int CHANNEL = 0xFF;
  /** The shift of the alpha channel in a pixel {@code 0xAARRGGBB}. */
  private static final int ALPHA_SHIFT = 24;
  /** The shift of the red channel in a pixel {@code 0xAARRGGBB}. */
  private static final int RED_SHIFT = 16;
  /** The index of the alpha byte in a pixel of PNG. */
  private static final int ALPHA_INDEX = 3;
  /** The index of the blue byte in a pixel of the picture: red, green, blue, alpha. */
  private static final int BLUE_INDEX = 2;

  /**
   * Prevents the instantiation of this utility class.
   */
  private PngEncoder() {
  }

  /**
   * Encodes a picture.
   *
   * @param argb the pixels, {@code width × height} values {@code 0xAARRGGBB}, row by row from the top left.
   * @param width the width of the picture, in pixels, positive.
   * @param height the height of the picture, in pixels, positive.
   * @param dpi the resolution, in dots per inch, positive and finite.
   *
   * @return the PNG file.
   *
   * @throws IllegalArgumentException if a size or the resolution is not positive, the resolution not finite, or the
   *     number of pixels is not {@code width × height}.
   */
  public static byte[] encode(final int[] argb, final int width, final int height, final double dpi) {
    if (width <= 0 || height <= 0) {
      throw new IllegalArgumentException("The size of a picture must be positive.");
    }
    if (argb.length != (long) width * height) {
      throw new IllegalArgumentException("The number of pixels must be the width times the height.");
    }
    if (dpi <= 0 || !Double.isFinite(dpi)) {
      throw new IllegalArgumentException("The resolution must be positive and finite.");
    }
    final ByteArrayOutputStream png = new ByteArrayOutputStream();
    png.writeBytes(MAGIC.getBytes(StandardCharsets.ISO_8859_1));
    png.writeBytes(chunk("IHDR", ByteBuffer.allocate(HEADER_SIZE).putInt(width).putInt(height).put((byte) BIT_DEPTH)
                                           .put((byte) TRUE_COLOUR_ALPHA).put((byte) 0).put((byte) 0).put((byte) 0)
                                           .array()));
    final int pixelsPerMetre = (int) Math.round(dpi * INCHES_PER_METRE);
    png.writeBytes(chunk("pHYs", ByteBuffer.allocate(PHYSICAL_SIZE).putInt(pixelsPerMetre).putInt(pixelsPerMetre)
                                           .put((byte) 1).array()));
    png.writeBytes(chunk("IDAT", compress(argb, width, height)));
    png.writeBytes(chunk("IEND", new byte[0]));
    return png.toByteArray();
  }

  /**
   * Encodes a picture into a stream.
   *
   * @param argb the pixels, {@code width × height} values {@code 0xAARRGGBB}, row by row from the top left.
   * @param width the width of the picture, in pixels, positive.
   * @param height the height of the picture, in pixels, positive.
   * @param dpi the resolution, in dots per inch, positive and finite.
   * @param out the stream, left open.
   *
   * @throws IOException if the stream cannot be written.
   * @throws IllegalArgumentException if the picture is invalid, as {@link #encode(int[], int, int, double)}.
   */
  public static void write(final int[] argb, final int width, final int height, final double dpi,
                           final OutputStream out) throws IOException {
    out.write(encode(argb, width, height, dpi));
  }

  /**
   * Filters and compresses the rows of a picture.
   *
   * <p>The rows are kept with one empty pixel on their left, and the row above the first one is empty, so that the
   * predictor needs no special case at the borders.</p>
   *
   * @param argb the pixels.
   * @param width the width.
   * @param height the height.
   *
   * @return the data of the chunk {@code IDAT}.
   */
  private static byte[] compress(final int[] argb, final int width, final int height) {
    final int stride = width * BYTES_PER_PIXEL;
    byte[] previous = new byte[stride + BYTES_PER_PIXEL];
    byte[] current = new byte[stride + BYTES_PER_PIXEL];
    final byte[] filtered = new byte[stride + 1];
    filtered[0] = PAETH;
    final ByteArrayOutputStream compressed = new ByteArrayOutputStream();
    final byte[] buffer = new byte[BUFFER_SIZE];
    final Deflater deflater = new Deflater();
    try {
      for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {
          final int pixel = argb[y * width + x];
          final int offset = BYTES_PER_PIXEL + x * BYTES_PER_PIXEL;
          current[offset] = (byte) (pixel >> RED_SHIFT);
          current[offset + 1] = (byte) (pixel >> CHANNEL_BITS);
          current[offset + BLUE_INDEX] = (byte) pixel;
          current[offset + ALPHA_INDEX] = (byte) (pixel >>> ALPHA_SHIFT);
        }
        for (int index = BYTES_PER_PIXEL; index < current.length; index++) {
          final int predicted = paethPredictor(current[index - BYTES_PER_PIXEL] & CHANNEL, previous[index] & CHANNEL,
                                               previous[index - BYTES_PER_PIXEL] & CHANNEL);
          filtered[index - BYTES_PER_PIXEL + 1] = (byte) (current[index] - predicted);
        }
        deflater.setInput(filtered);
        while (!deflater.needsInput()) {
          compressed.write(buffer, 0, deflater.deflate(buffer));
        }
        final byte[] swap = previous;
        previous = current;
        current = swap;
      }
      deflater.finish();
      while (!deflater.finished()) {
        compressed.write(buffer, 0, deflater.deflate(buffer));
      }
    } finally {
      deflater.end();
    }
    return compressed.toByteArray();
  }

  /**
   * Predicts a byte with the Paeth predictor: the neighbour closest to {@code left + up - upLeft}, the left one first,
   * then the upper one.
   *
   * @param left the byte of the pixel on the left, between 0 and 255.
   * @param up the byte of the pixel above, between 0 and 255.
   * @param upLeft the byte of the pixel above on the left, between 0 and 255.
   *
   * @return the byte predicted.
   */
  static int paethPredictor(final int left, final int up, final int upLeft) {
    final int estimate = left + up - upLeft;
    final int toLeft = Math.abs(estimate - left);
    final int toUp = Math.abs(estimate - up);
    final int toUpLeft = Math.abs(estimate - upLeft);
    if (toLeft <= toUp && toLeft <= toUpLeft) {
      return left;
    }
    return (toUp <= toUpLeft) ? up : upLeft;
  }

  /**
   * Returns a chunk: its length, its type, its data and the CRC-32 of its type and data.
   *
   * @param type the type, four ASCII letters.
   * @param data the data.
   *
   * @return the bytes of the chunk.
   */
  private static byte[] chunk(final String type, final byte[] data) {
    final byte[] name = type.getBytes(StandardCharsets.US_ASCII);
    final CRC32 crc = new CRC32();
    crc.update(name);
    crc.update(data);
    return ByteBuffer.allocate(data.length + CHUNK_OVERHEAD).putInt(data.length).put(name).put(data)
                     .putInt((int) crc.getValue()).array();
  }

}
