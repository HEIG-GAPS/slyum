package ch.heig.sipa.slyum.render.export;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the encoding of pictures as JPEG files: the markers, the coding of the blocks, and the pictures decoded back
 * by the decoder of the JDK ({@link ImageIO}), used by the tests only as an independent reader of the files.
 */
final class JpegEncoderTest {

  /** A resolution of screen. */
  private static final double DPI = 96;
  /** The width of the picture, not a multiple of 8, so that the border blocks repeat the last column. */
  private static final int WIDTH = 37;
  /** The height of the picture, not a multiple of 8. */
  private static final int HEIGHT = 21;
  /** The column where the red area ends and the blue one starts. */
  private static final int SPLIT = 16;
  /** The rows of the transparent band at the top. */
  private static final int TRANSPARENT_ROWS = 8;
  /** Opaque red. */
  private static final int RED = 0xFFFF0000;
  /** Opaque blue. */
  private static final int BLUE = 0xFF0000FF;
  /** Transparent black, composed over white. */
  private static final int TRANSPARENT = 0x00000000;
  /** Opaque white, as the transparent pixels are composed. */
  private static final int WHITE = 0xFFFFFF;
  /** The largest difference of a channel after the compression, in the middle of a flat area. */
  private static final int TOLERANCE = 12;
  /** The mask of a byte. */
  private static final int BYTE = 0xFF;
  /** The number of bits of a byte. */
  private static final int BYTE_BITS = 8;
  /** The shift of the red channel. */
  private static final int RED_SHIFT = 16;
  /** The offset of the density in the file: SOI (2), APP0 marker and length (4), "JFIF\0" (5), version (2), unit. */
  private static final int DENSITY = 14;
  /** The offset of the unit of the density in the file. */
  private static final int UNIT = 13;
  /** The side of the noisy picture, whose coded data holds bytes 0xFF. */
  private static final int NOISY = 64;
  /** The seed of the noisy picture. */
  private static final long SEED = 7;
  /** A resolution too high for JFIF. */
  private static final double HIGH_DPI = 1e6;
  /** A resolution below one dot per inch. */
  private static final double LOW_DPI = 0.1;
  /** A value of size 3. */
  private static final int SIZE_THREE = -4;
  /** The size of {@link #SIZE_THREE}. */
  private static final int THREE = 3;
  /** A positive value of size 3. */
  private static final int FIVE = 5;
  /** The symbol of a run of 14 zeros followed by a value of size 1. */
  private static final int RUN_FOURTEEN_SIZE_ONE = 0xE1;
  /** The index of the last coefficient of a block, the same row by row and in zigzag order. */
  private static final int LAST = 63;
  /** The first bytes of a JPEG file: SOI and the marker APP0. */
  private static final byte[] START = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
  /** The last bytes of a JPEG file: EOI. */
  private static final byte[] END = {(byte) 0xFF, (byte) 0xD9};
  /** The identifier of JFIF. */
  private static final String JFIF = "JFIF";
  /** The offset of the identifier of JFIF: after SOI (2), the marker APP0 (2) and its length (2). */
  private static final int JFIF_OFFSET = 6;
  /** The byte of the bits {@code 0111 1111}: a 0 completed with bits 1. */
  private static final int ZERO_COMPLETED = 0x7F;

  /**
   * Returns the picture of the tests: a transparent band at the top, then red on the left and blue on the right.
   *
   * @return the pixels, row by row.
   */
  private static int[] picture() {
    final int[] argb = new int[WIDTH * HEIGHT];
    for (int y = 0; y < HEIGHT; y++) {
      for (int x = 0; x < WIDTH; x++) {
        argb[y * WIDTH + x] = y < TRANSPARENT_ROWS ? TRANSPARENT : x < SPLIT ? RED : BLUE;
      }
    }
    return argb;
  }

  /**
   * Decodes a JPEG file with the decoder of the JDK.
   *
   * @param jpeg the file.
   *
   * @return the picture.
   *
   * @throws IOException if the file cannot be decoded.
   */
  private static BufferedImage decode(final byte[] jpeg) throws IOException {
    final BufferedImage image = ImageIO.read(new ByteArrayInputStream(jpeg));
    assertNotNull(image, "a JPEG picture");
    return image;
  }

  /**
   * Tells whether a decoded colour is close to the expected one, channel by channel.
   *
   * @param expected the colour, {@code 0xRRGGBB}.
   * @param actual the colour decoded, {@code 0xAARRGGBB}.
   *
   * @return {@code true} if no channel differs by more than {@link #TOLERANCE}.
   */
  private static boolean close(final int expected, final int actual) {
    for (int shift = 0; shift <= RED_SHIFT; shift += BYTE_BITS) {
      if (Math.abs((expected >> shift & BYTE) - (actual >> shift & BYTE)) > TOLERANCE) {
        return false;
      }
    }
    return true;
  }

  /**
   * A picture is decoded back with its size and its colours, the transparent pixels composed over white, the borders
   * included.
   *
   * @throws IOException if the file cannot be decoded.
   */
  @Test
  @DisplayName("JPEG: a picture is decoded back with its size, its colours, and white for the transparent pixels")
  void testRoundTrip() throws IOException {
    final BufferedImage image = decode(JpegEncoder.encode(picture(), WIDTH, HEIGHT, DPI));
    assertAll(
        () -> assertEquals(WIDTH, image.getWidth()),
        () -> assertEquals(HEIGHT, image.getHeight()),
        () -> assertTrue(close(WHITE, image.getRGB(SPLIT, TRANSPARENT_ROWS / 2)), "white"),
        () -> assertTrue(close(RED, image.getRGB(SPLIT / 2, HEIGHT - 2)), "red"),
        () -> assertTrue(close(BLUE, image.getRGB(WIDTH - 1, HEIGHT - 1)), "blue at the bottom right corner"));
  }

  /**
   * A noisy picture, whose coded data holds bytes {@code 0xFF} and long runs, is still decoded.
   *
   * @throws IOException if the file cannot be decoded.
   */
  @Test
  @DisplayName("JPEG: a noisy picture is decoded back, its coded bytes 0xFF stuffed")
  void testNoisy() throws IOException {
    final int[] argb = new SplittableRandom(SEED).ints(NOISY * NOISY).toArray();
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    JpegEncoder.write(argb, NOISY, NOISY, DPI, out);
    final BufferedImage image = decode(out.toByteArray());
    assertAll(
        () -> assertEquals(NOISY, image.getWidth()),
        () -> assertEquals(NOISY, image.getHeight()));
  }

  /**
   * The file starts with SOI and the segment JFIF holding the resolution, kept between 1 and 65535, and ends with
   * EOI.
   */
  @Test
  @DisplayName("JPEG: the file is a JFIF file holding its resolution in dots per inch")
  void testMarkers() {
    final byte[] jpeg = JpegEncoder.encode(picture(), WIDTH, HEIGHT, DPI);
    final byte[] high = JpegEncoder.encode(picture(), WIDTH, HEIGHT, HIGH_DPI);
    final byte[] low = JpegEncoder.encode(picture(), WIDTH, HEIGHT, LOW_DPI);
    assertAll(
        () -> assertArrayEquals(START, Arrays.copyOf(jpeg, START.length)),
        () -> assertEquals(JFIF, new String(jpeg, JFIF_OFFSET, JFIF.length(), StandardCharsets.US_ASCII)),
        () -> assertEquals(1, jpeg[UNIT]),
        () -> assertEquals((int) DPI, density(jpeg)),
        () -> assertEquals(JpegEncoder.MAX_SIZE, density(high)),
        () -> assertEquals(1, density(low)),
        () -> assertArrayEquals(END, Arrays.copyOfRange(jpeg, jpeg.length - END.length, jpeg.length)));
  }

  /**
   * Returns the horizontal density of a JFIF file.
   *
   * @param jpeg the file.
   *
   * @return the density.
   */
  private static int density(final byte[] jpeg) {
    return (jpeg[DENSITY] & BYTE) << BYTE_BITS | jpeg[DENSITY + 1] & BYTE;
  }

  /**
   * An invalid size, a wrong number of pixels or an invalid resolution is rejected.
   */
  @Test
  @DisplayName("JPEG: an invalid size, number of pixels or resolution is rejected")
  void testInvalid() {
    final int[] one = {RED};
    final int[] wide = new int[JpegEncoder.MAX_SIZE + 1];
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, () -> JpegEncoder.encode(one, 0, 1, DPI)),
        () -> assertThrows(IllegalArgumentException.class, () -> JpegEncoder.encode(one, 1, 0, DPI)),
        () -> assertThrows(IllegalArgumentException.class,
                           () -> JpegEncoder.encode(wide, JpegEncoder.MAX_SIZE + 1, 1, DPI)),
        () -> assertThrows(IllegalArgumentException.class,
                           () -> JpegEncoder.encode(wide, 1, JpegEncoder.MAX_SIZE + 1, DPI)),
        () -> assertThrows(IllegalArgumentException.class, () -> JpegEncoder.encode(one, 2, 1, DPI)),
        () -> assertThrows(IllegalArgumentException.class, () -> JpegEncoder.encode(one, 1, 1, 0)),
        () -> assertThrows(IllegalArgumentException.class, () -> JpegEncoder.encode(one, 1, 1, Double.NaN)),
        () -> assertThrows(IllegalArgumentException.class,
                           () -> JpegEncoder.encode(one, 1, 1, Double.POSITIVE_INFINITY)));
  }

  /**
   * The size of a value is the number of bits of its magnitude, and a negative value is coded by its complement to
   * one.
   */
  @Test
  @DisplayName("JPEG: the size and the bits of the coefficients follow T.81")
  void testAmplitude() {
    assertAll(
        () -> assertEquals(0, JpegEncoder.size(0)),
        () -> assertEquals(THREE, JpegEncoder.size(SIZE_THREE)),
        () -> assertEquals(THREE, JpegEncoder.size(FIVE)),
        () -> assertEquals(FIVE, JpegEncoder.amplitude(FIVE, THREE)),
        () -> assertEquals(THREE, JpegEncoder.amplitude(SIZE_THREE, THREE)),
        () -> assertEquals(0, JpegEncoder.amplitude(-1, 1)));
  }

  /**
   * A block whose only AC coefficient is the last one codes its 62 zeros as three runs of 16 and a run of 14; a block
   * without AC coefficient ends with the end of block.
   */
  @Test
  @DisplayName("JPEG: the long runs of zeros are split by runs of 16, the final zeros coded as the end of block")
  void testBlock() {
    final JpegEncoder.Huffman table = new JpegEncoder.Huffman(
        new int[] {0, 3, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
        new int[] {JpegEncoder.END_OF_BLOCK, JpegEncoder.ZERO_RUN, RUN_FOURTEEN_SIZE_ONE});
    final int[] last = new int[JpegEncoder.SAMPLES];
    last[LAST] = 1;
    final ByteArrayOutputStream actual = new ByteArrayOutputStream();
    final JpegEncoder.Coder coder = new JpegEncoder.Coder(actual);
    JpegEncoder.encodeBlock(coder, last, 0, table, table);
    JpegEncoder.encodeBlock(coder, new int[JpegEncoder.SAMPLES], 0, table, table);
    coder.flush();
    final ByteArrayOutputStream expected = new ByteArrayOutputStream();
    final JpegEncoder.Coder reference = new JpegEncoder.Coder(expected);
    table.write(reference, 0);
    table.write(reference, JpegEncoder.ZERO_RUN);
    table.write(reference, JpegEncoder.ZERO_RUN);
    table.write(reference, JpegEncoder.ZERO_RUN);
    table.write(reference, RUN_FOURTEEN_SIZE_ONE);
    reference.write(1, 1);
    table.write(reference, 0);
    table.write(reference, JpegEncoder.END_OF_BLOCK);
    reference.flush();
    assertArrayEquals(expected.toByteArray(), actual.toByteArray());
  }

  /**
   * A coded byte {@code 0xFF} is followed by {@code 0x00}, and the last byte is completed with bits 1.
   */
  @Test
  @DisplayName("JPEG: a coded byte 0xFF is stuffed and the last byte completed with bits 1")
  void testCoder() {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    final JpegEncoder.Coder coder = new JpegEncoder.Coder(out);
    coder.write(BYTE, BYTE_BITS);
    coder.write(0, 1);
    coder.flush();
    coder.flush();
    assertArrayEquals(new byte[] {(byte) BYTE, 0, ZERO_COMPLETED}, out.toByteArray());
  }

}
