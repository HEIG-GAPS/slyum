package ch.heig.sipa.slyum.render.export;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the encoding of pictures as PNG files, decoded back with {@link Inflater}.
 */
final class PngEncoderTest {

  /** The signature of a PNG file: byte 0x89, "PNG", CR, LF, SUB and LF, in ISO-8859-1. */
  private static final byte[] SIGNATURE = "\u0089PNG\r\n\u001A\n".getBytes(StandardCharsets.ISO_8859_1);
  /** A resolution of screen. */
  private static final double DPI = 96;
  /** The pixels per metre of that resolution: 96 / 0.0254, rounded. */
  private static final int PIXELS_PER_METRE = 3780;
  /** The width of the small picture. */
  private static final int WIDTH = 3;
  /** The height of the small picture. */
  private static final int HEIGHT = 2;
  /** The pixels of the small picture: opaque, translucent and transparent colours. */
  private static final int[] PIXELS = {0xFFFF0000, 0x8000FF00, 0x00000000, 0xFF0000FF, 0xFFFFFFFF, 0x7F123456};
  /** The side of the large picture, whose compressed data is larger than the buffer of compression. */
  private static final int LARGE = 256;
  /** The seed of the pixels of the large picture. */
  private static final long SEED = 42;
  /** The size of the CRC of a chunk. */
  private static final int CRC_SIZE = 4;
  /** The size of the header of the picture. */
  private static final int HEADER_SIZE = 13;
  /** The bit depth expected. */
  private static final int BIT_DEPTH = 8;
  /** The colour type expected: true colour with alpha. */
  private static final int COLOUR_TYPE = 6;
  /** The mask of a byte. */
  private static final int BYTE = 0xFF;
  /** The shift of the red channel. */
  private static final int RED_SHIFT = 16;
  /** The shift of the green channel. */
  private static final int GREEN_SHIFT = 8;
  /** The shift of the alpha channel. */
  private static final int ALPHA_SHIFT = 24;
  /** The index of the blue byte of a pixel. */
  private static final int BLUE_INDEX = 2;
  /** The index of the alpha byte of a pixel. */
  private static final int ALPHA_INDEX = 3;
  /** The index of the bit depth in the header. */
  private static final int DEPTH_INDEX = 8;
  /** The index of the colour type in the header. */
  private static final int TYPE_INDEX = 9;
  /** The index of the unit in the chunk of the physical size. */
  private static final int UNIT_INDEX = 8;
  /** A neighbour of the Paeth predictor. */
  private static final int FIVE = 5;
  /** A neighbour of the Paeth predictor. */
  private static final int EIGHT = 8;
  /** A neighbour of the Paeth predictor. */
  private static final int TEN = 10;

  /**
   * Splits a PNG file into its chunks, checking the CRC of each one.
   *
   * @param png the file.
   *
   * @return the data of the chunks by type, in order.
   */
  private static Map<String, byte[]> chunks(final byte[] png) {
    assertArrayEquals(SIGNATURE, Arrays.copyOf(png, SIGNATURE.length));
    final Map<String, byte[]> chunks = new LinkedHashMap<>();
    final ByteBuffer buffer = ByteBuffer.wrap(png, SIGNATURE.length, png.length - SIGNATURE.length);
    while (buffer.hasRemaining()) {
      final int length = buffer.getInt();
      final byte[] type = new byte[CRC_SIZE];
      buffer.get(type);
      final byte[] data = new byte[length];
      buffer.get(data);
      final CRC32 crc = new CRC32();
      crc.update(type);
      crc.update(data);
      assertEquals((int) crc.getValue(), buffer.getInt());
      chunks.put(new String(type, StandardCharsets.US_ASCII), data);
    }
    return chunks;
  }

  /**
   * Decodes the pixels of a PNG file: inflates its data and reverses the filters of its rows.
   *
   * @param png the file.
   * @param width the width of the picture.
   * @param height the height of the picture.
   *
   * @return the pixels, {@code 0xAARRGGBB}.
   *
   * @throws DataFormatException if the data is not compressed with Deflate.
   */
  private static int[] decode(final byte[] png, final int width, final int height) throws DataFormatException {
    final int stride = width * PngEncoder.BYTES_PER_PIXEL;
    final byte[] raw = new byte[(stride + 1) * height];
    try (Inflater inflater = new Inflater()) {
      inflater.setInput(chunks(png).get("IDAT"));
      assertEquals(raw.length, inflater.inflate(raw));
      assertTrue(inflater.finished());
    }
    final int[] pixels = new int[width * height];
    final byte[] previous = new byte[stride];
    final byte[] current = new byte[stride];
    for (int y = 0; y < height; y++) {
      final int row = y * (stride + 1);
      assertEquals(PngEncoder.PAETH, raw[row]);
      for (int index = 0; index < stride; index++) {
        final int left = index < PngEncoder.BYTES_PER_PIXEL ? 0 : current[index - PngEncoder.BYTES_PER_PIXEL] & BYTE;
        final int upLeft = index < PngEncoder.BYTES_PER_PIXEL ? 0
                                                              : previous[index - PngEncoder.BYTES_PER_PIXEL] & BYTE;
        current[index] = (byte) (raw[row + 1 + index]
                                 + PngEncoder.paethPredictor(left, previous[index] & BYTE, upLeft));
      }
      for (int x = 0; x < width; x++) {
        final int offset = x * PngEncoder.BYTES_PER_PIXEL;
        pixels[y * width + x] = (current[offset + ALPHA_INDEX] & BYTE) << ALPHA_SHIFT
                                | (current[offset] & BYTE) << RED_SHIFT
                                | (current[offset + 1] & BYTE) << GREEN_SHIFT | current[offset + BLUE_INDEX] & BYTE;
      }
      System.arraycopy(current, 0, previous, 0, stride);
    }
    return pixels;
  }

  /**
   * The file has the chunks of a PNG file of true colour with alpha, 8 bits, and the resolution given.
   */
  @Test
  @DisplayName("PNG: IHDR (colour type 6, 8 bits), pHYs of the resolution, IDAT and IEND, with valid CRCs")
  void testChunks() {
    final Map<String, byte[]> chunks = chunks(PngEncoder.encode(PIXELS, WIDTH, HEIGHT, DPI));
    final ByteBuffer header = ByteBuffer.wrap(chunks.get("IHDR"));
    final ByteBuffer physical = ByteBuffer.wrap(chunks.get("pHYs"));
    assertAll(() -> assertArrayEquals(new String[] {"IHDR", "pHYs", "IDAT", "IEND"},
                                      chunks.keySet().toArray(new String[0])),
              () -> assertEquals(HEADER_SIZE, header.capacity()),
              () -> assertEquals(WIDTH, header.getInt(0)),
              () -> assertEquals(HEIGHT, header.getInt(CRC_SIZE)),
              () -> assertEquals(BIT_DEPTH, header.get(DEPTH_INDEX)),
              () -> assertEquals(COLOUR_TYPE, header.get(TYPE_INDEX)),
              () -> assertEquals(PIXELS_PER_METRE, physical.getInt(0)),
              () -> assertEquals(PIXELS_PER_METRE, physical.getInt(CRC_SIZE)),
              () -> assertEquals(1, physical.get(UNIT_INDEX)),
              () -> assertEquals(0, chunks.get("IEND").length));
  }

  /**
   * The pixels decoded are the pixels encoded, transparency included.
   *
   * @throws DataFormatException if the data is not compressed with Deflate.
   */
  @Test
  @DisplayName("PNG: the pixels decoded with Inflater and the Paeth filter are the pixels encoded")
  void testPixels() throws DataFormatException {
    assertArrayEquals(PIXELS, decode(PngEncoder.encode(PIXELS, WIDTH, HEIGHT, DPI), WIDTH, HEIGHT));
  }

  /**
   * A large picture, whose compressed data needs several buffers, is decoded back.
   */
  @Test
  @DisplayName("PNG: a large noisy picture is encoded and decoded back")
  void testLarge() {
    final int[] pixels = new SplittableRandom(SEED).ints((long) LARGE * LARGE).toArray();
    final byte[] png = PngEncoder.encode(pixels, LARGE, LARGE, DPI);
    assertAll(() -> assertTrue(png.length > LARGE * LARGE),
              () -> assertArrayEquals(pixels, decode(png, LARGE, LARGE)));
  }

  /**
   * The file is written into a stream.
   *
   * @throws IOException if the stream cannot be written.
   */
  @Test
  @DisplayName("PNG: the file written into a stream is the file encoded")
  void testWrite() throws IOException {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    PngEncoder.write(PIXELS, WIDTH, HEIGHT, DPI, out);
    assertArrayEquals(PngEncoder.encode(PIXELS, WIDTH, HEIGHT, DPI), out.toByteArray());
  }

  /**
   * An invalid picture is rejected.
   */
  @Test
  @DisplayName("PNG: an empty size, a wrong number of pixels or an invalid resolution is rejected")
  void testInvalid() {
    assertAll(() -> assertThrows(IllegalArgumentException.class, () -> PngEncoder.encode(new int[0], 0, 1, DPI)),
              () -> assertThrows(IllegalArgumentException.class, () -> PngEncoder.encode(new int[0], 1, 0, DPI)),
              () -> assertThrows(IllegalArgumentException.class, () -> PngEncoder.encode(PIXELS, WIDTH, WIDTH, DPI)),
              () -> assertThrows(IllegalArgumentException.class, () -> PngEncoder.encode(PIXELS, WIDTH, HEIGHT, 0)),
              () -> assertThrows(IllegalArgumentException.class,
                                 () -> PngEncoder.encode(PIXELS, WIDTH, HEIGHT, Double.NaN)),
              () -> assertThrows(IllegalArgumentException.class,
                                 () -> PngEncoder.encode(PIXELS, WIDTH, HEIGHT, Double.POSITIVE_INFINITY)));
  }

  /**
   * The Paeth predictor chooses the left neighbour first, then the upper one, then the upper left one.
   */
  @Test
  @DisplayName("PNG: the Paeth predictor prefers left, then up, then up-left")
  void testPaeth() {
    assertAll(() -> assertEquals(0, PngEncoder.paethPredictor(0, 0, 0)),
              () -> assertEquals(TEN, PngEncoder.paethPredictor(0, TEN, 0)),
              () -> assertEquals(EIGHT, PngEncoder.paethPredictor(FIVE, TEN, EIGHT)),
              () -> assertEquals(EIGHT, PngEncoder.paethPredictor(TEN, FIVE, EIGHT)),
              () -> assertEquals(TEN, PngEncoder.paethPredictor(TEN, 0, 0)));
  }

}
