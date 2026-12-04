package ch.heig.sipa.slyum.render.export;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Encodes the pixels of a picture as a JPEG file (JFIF): baseline, 8 bits, three components Y, Cb and Cr without
 * subsampling, so that the thin lines and the texts of a diagram stay sharp, at a quality of {@value #QUALITY}; the
 * resolution is recorded.
 *
 * <p><b>Algorithm</b> (ITU-T T.81, JFIF 1.02): JPEG has no transparency, so each pixel is first composed over white;
 * its colour is converted into Y, Cb and Cr (JFIF), and each component is cut into blocks of 8 × 8 samples, the blocks
 * of the right and bottom borders repeating the last column and row. Each block, shifted by -128, is transformed by the
 * discrete cosine transform, divided by the quantization tables of the annex K of T.81 scaled to the quality as the
 * Independent JPEG Group does, rounded, then coded in zigzag order with the Huffman tables of the annex K: the
 * difference of the DC coefficient with the one of the previous block of the component, then the runs of zeros and the
 * values of the AC coefficients. The coded bytes {@code 0xFF} are followed by a byte {@code 0x00}, and the last byte is
 * completed with bits 1. The markers are SOI, APP0 (JFIF, the resolution in dots per inch), DQT, SOF0, DHT, SOS and
 * EOI.</p>
 *
 * <p>The pixels are given as for {@link PngEncoder}: one {@code int} per pixel, {@code 0xAARRGGBB} not premultiplied,
 * row by row from the top left.</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
public final class JpegEncoder {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The quality of the pictures, from 1 to 100; at least 50, so that the tables are scaled down. */
  private static final int QUALITY = 90;
  /** The largest width or height of a JPEG picture, in pixels. */
  public static final int MAX_SIZE = 0xFFFF;
  /** The side of a block, in samples. */
  private static final int BLOCK = 8;
  /** The number of samples of a block. */
  public static final int SAMPLES = BLOCK * BLOCK;
  /** The order of the coefficients of a block in the file: the index, row by row, of each coefficient in zigzag. */
  private static final int[] ZIGZAG = {
      0, 1, 8, 16, 9, 2, 3, 10, 17, 24, 32, 25, 18, 11, 4, 5,
      12, 19, 26, 33, 40, 48, 41, 34, 27, 20, 13, 6, 7, 14, 21, 28,
      35, 42, 49, 56, 57, 50, 43, 36, 29, 22, 15, 23, 30, 37, 44, 51,
      58, 59, 52, 45, 38, 31, 39, 46, 53, 60, 61, 54, 47, 55, 62, 63};
  /** The quantization table of the luminance of T.81 annex K (table K.1), row by row. */
  private static final int[] LUMINANCE_QUANTIZATION = {
      16, 11, 10, 16, 24, 40, 51, 61, 12, 12, 14, 19, 26, 58, 60, 55,
      14, 13, 16, 24, 40, 57, 69, 56, 14, 17, 22, 29, 51, 87, 80, 62,
      18, 22, 37, 56, 68, 109, 103, 77, 24, 35, 55, 64, 81, 104, 113, 92,
      49, 64, 78, 87, 103, 121, 120, 101, 72, 92, 95, 98, 112, 100, 103, 99};
  /** The quantization table of the chrominance of T.81 annex K (table K.2), row by row. */
  private static final int[] CHROMINANCE_QUANTIZATION = {
      17, 18, 24, 47, 99, 99, 99, 99, 18, 21, 26, 66, 99, 99, 99, 99,
      24, 26, 56, 99, 99, 99, 99, 99, 47, 66, 99, 99, 99, 99, 99, 99,
      99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99,
      99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99};
  /** The number of codes of each length, 1 to 16 bits, of the DC coefficients of the luminance (table K.3). */
  private static final int[] DC_LUMINANCE_BITS = {0, 1, 5, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0};
  /** The values of the DC coefficients of the luminance, in the order of their codes (table K.3). */
  private static final int[] DC_LUMINANCE_VALUES = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
  /** The number of codes of each length of the DC coefficients of the chrominance (table K.4). */
  private static final int[] DC_CHROMINANCE_BITS = {0, 3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0};
  /** The values of the DC coefficients of the chrominance (table K.4). */
  private static final int[] DC_CHROMINANCE_VALUES = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
  /** The number of codes of each length of the AC coefficients of the luminance (table K.5). */
  private static final int[] AC_LUMINANCE_BITS = {0, 2, 1, 3, 3, 2, 4, 3, 5, 5, 4, 4, 0, 0, 1, 0x7d};
  /** The values of the AC coefficients of the luminance: run of zeros and size (table K.5). */
  private static final int[] AC_LUMINANCE_VALUES = {
      0x01, 0x02, 0x03, 0x00, 0x04, 0x11, 0x05, 0x12, 0x21, 0x31, 0x41, 0x06, 0x13, 0x51, 0x61, 0x07,
      0x22, 0x71, 0x14, 0x32, 0x81, 0x91, 0xa1, 0x08, 0x23, 0x42, 0xb1, 0xc1, 0x15, 0x52, 0xd1, 0xf0,
      0x24, 0x33, 0x62, 0x72, 0x82, 0x09, 0x0a, 0x16, 0x17, 0x18, 0x19, 0x1a, 0x25, 0x26, 0x27, 0x28,
      0x29, 0x2a, 0x34, 0x35, 0x36, 0x37, 0x38, 0x39, 0x3a, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x49,
      0x4a, 0x53, 0x54, 0x55, 0x56, 0x57, 0x58, 0x59, 0x5a, 0x63, 0x64, 0x65, 0x66, 0x67, 0x68, 0x69,
      0x6a, 0x73, 0x74, 0x75, 0x76, 0x77, 0x78, 0x79, 0x7a, 0x83, 0x84, 0x85, 0x86, 0x87, 0x88, 0x89,
      0x8a, 0x92, 0x93, 0x94, 0x95, 0x96, 0x97, 0x98, 0x99, 0x9a, 0xa2, 0xa3, 0xa4, 0xa5, 0xa6, 0xa7,
      0xa8, 0xa9, 0xaa, 0xb2, 0xb3, 0xb4, 0xb5, 0xb6, 0xb7, 0xb8, 0xb9, 0xba, 0xc2, 0xc3, 0xc4, 0xc5,
      0xc6, 0xc7, 0xc8, 0xc9, 0xca, 0xd2, 0xd3, 0xd4, 0xd5, 0xd6, 0xd7, 0xd8, 0xd9, 0xda, 0xe1, 0xe2,
      0xe3, 0xe4, 0xe5, 0xe6, 0xe7, 0xe8, 0xe9, 0xea, 0xf1, 0xf2, 0xf3, 0xf4, 0xf5, 0xf6, 0xf7, 0xf8,
      0xf9, 0xfa};
  /** The number of codes of each length of the AC coefficients of the chrominance (table K.6). */
  private static final int[] AC_CHROMINANCE_BITS = {0, 2, 1, 2, 4, 4, 3, 4, 7, 5, 4, 4, 0, 1, 2, 0x77};
  /** The values of the AC coefficients of the chrominance (table K.6). */
  private static final int[] AC_CHROMINANCE_VALUES = {
      0x00, 0x01, 0x02, 0x03, 0x11, 0x04, 0x05, 0x21, 0x31, 0x06, 0x12, 0x41, 0x51, 0x07, 0x61, 0x71,
      0x13, 0x22, 0x32, 0x81, 0x08, 0x14, 0x42, 0x91, 0xa1, 0xb1, 0xc1, 0x09, 0x23, 0x33, 0x52, 0xf0,
      0x15, 0x62, 0x72, 0xd1, 0x0a, 0x16, 0x24, 0x34, 0xe1, 0x25, 0xf1, 0x17, 0x18, 0x19, 0x1a, 0x26,
      0x27, 0x28, 0x29, 0x2a, 0x35, 0x36, 0x37, 0x38, 0x39, 0x3a, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48,
      0x49, 0x4a, 0x53, 0x54, 0x55, 0x56, 0x57, 0x58, 0x59, 0x5a, 0x63, 0x64, 0x65, 0x66, 0x67, 0x68,
      0x69, 0x6a, 0x73, 0x74, 0x75, 0x76, 0x77, 0x78, 0x79, 0x7a, 0x82, 0x83, 0x84, 0x85, 0x86, 0x87,
      0x88, 0x89, 0x8a, 0x92, 0x93, 0x94, 0x95, 0x96, 0x97, 0x98, 0x99, 0x9a, 0xa2, 0xa3, 0xa4, 0xa5,
      0xa6, 0xa7, 0xa8, 0xa9, 0xaa, 0xb2, 0xb3, 0xb4, 0xb5, 0xb6, 0xb7, 0xb8, 0xb9, 0xba, 0xc2, 0xc3,
      0xc4, 0xc5, 0xc6, 0xc7, 0xc8, 0xc9, 0xca, 0xd2, 0xd3, 0xd4, 0xd5, 0xd6, 0xd7, 0xd8, 0xd9, 0xda,
      0xe2, 0xe3, 0xe4, 0xe5, 0xe6, 0xe7, 0xe8, 0xe9, 0xea, 0xf2, 0xf3, 0xf4, 0xf5, 0xf6, 0xf7, 0xf8,
      0xf9, 0xfa};
  /** The symbol of a run of 16 zeros in the AC coefficients. */
  public static final int ZERO_RUN = 0xF0;
  /** The symbol of the end of a block, when its last coefficients are all zero. */
  public static final int END_OF_BLOCK = 0x00;
  /** The longest run of zeros a symbol of the AC coefficients holds. */
  private static final int LONGEST_RUN = 15;
  /** The shift of the run of zeros in a symbol of the AC coefficients. */
  private static final int RUN_SHIFT = 4;
  /** The number of components: Y, Cb, Cr. */
  private static final int COMPONENTS = 3;
  /** The largest value of a sample or of a channel. */
  private static final int MAX_SAMPLE = 255;
  /** The middle of the samples, subtracted before the transform and added to Cb and Cr. */
  private static final double MIDDLE = 128;
  /** The mask of a byte. */
  private static final int BYTE = 0xFF;
  /** The number of bits of a byte. */
  private static final int BYTE_BITS = 8;
  /** The shift of the alpha channel in a pixel {@code 0xAARRGGBB}. */
  private static final int ALPHA_SHIFT = 24;
  /** The shift of the red channel in a pixel {@code 0xAARRGGBB}. */
  private static final int RED_SHIFT = 16;
  /** The marker of the start of the image. */
  private static final int SOI = 0xD8;
  /** The marker of the segment of the application 0, JFIF. */
  private static final int APP0 = 0xE0;
  /** The marker of the quantization tables. */
  private static final int DQT = 0xDB;
  /** The marker of the start of a baseline frame. */
  private static final int SOF0 = 0xC0;
  /** The marker of the Huffman tables. */
  private static final int DHT = 0xC4;
  /** The marker of the start of the scan. */
  private static final int SOS = 0xDA;
  /** The marker of the end of the image. */
  private static final int EOI = 0xD9;
  /** The version of JFIF: 1.02. */
  private static final int JFIF_MINOR = 2;
  /** The unit of the density of JFIF: dots per inch. */
  private static final int DOTS_PER_INCH = 1;
  /** The class of a Huffman table of the AC coefficients, shifted into the high half of its byte. */
  private static final int AC_CLASS = 0x10;
  /** The sampling factors of a component, horizontal and vertical: 1 × 1, no subsampling. */
  private static final int NO_SUBSAMPLING = 0x11;
  /** The last index of the coefficients of a block, the end of the spectral selection. */
  private static final int LAST_COEFFICIENT = SAMPLES - 1;
  /** The conversion of red, green and blue into Y, Cb and Cr of JFIF, row by row, before the offsets. */
  private static final double[] TO_YCBCR = {
      0.299, 0.587, 0.114,
      -0.168736, -0.331264, 0.5,
      0.5, -0.418688, -0.081312};
  /** The offsets of Y, Cb and Cr of JFIF. */
  private static final double[] YCBCR_OFFSETS = {0, MIDDLE, MIDDLE};
  /** The scale of the quantization tables at the quality 50, in percent. */
  private static final int PERCENT = 100;
  /** The number of bytes of a word, a number on two bytes: a length, a size, a density, a version. */
  private static final int WORD = 2;
  /** The number of quantization tables: the luminance and the chrominance. */
  private static final int QUANTIZATION_TABLES = 2;
  /** The slope of the scale of the quantization tables of the IJG, {@code 200 − 2 × quality} percent. */
  private static final int QUALITY_SLOPE = 2;
  /** The half of {@link #PERCENT}, added before the division to round it. */
  private static final int HALF_PERCENT = PERCENT / 2;
  /** The factor of the half of a value. */
  private static final double HALF = 0.5;
  /** The period of the cosines of the transform: twice the side of a block. */
  private static final int PERIOD = 2 * BLOCK;
  /** The column of the blue channel in a row of {@link #TO_YCBCR} (the green one being 1). */
  private static final int BLUE_COLUMN = 2;
  /** The cosines of the transform, scaled: {@code C(u) / 2 × cos((2x + 1) u π / 16)} at {@code [u * 8 + x]}. */
  private static final double[] COSINES = cosines();

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Prevents the instantiation of this utility class.
   */
  private JpegEncoder() {
  }

  // *******************************************************************************************************************
  // Encoding
  // *******************************************************************************************************************

  /**
   * Encodes a picture.
   *
   * @param argb the pixels, {@code width × height} values {@code 0xAARRGGBB}, row by row from the top left.
   * @param width the width of the picture, in pixels, from 1 to {@value #MAX_SIZE}.
   * @param height the height of the picture, in pixels, from 1 to {@value #MAX_SIZE}.
   * @param dpi the resolution, in dots per inch, positive and finite.
   *
   * @return the JPEG file.
   *
   * @throws IllegalArgumentException if a size is not between 1 and {@value #MAX_SIZE}, the resolution is not
   *     positive and finite, or the number of pixels is not {@code width × height}.
   */
  public static byte[] encode(final int[] argb, final int width, final int height, final double dpi) {
    if (width <= 0 || height <= 0 || width > MAX_SIZE || height > MAX_SIZE) {
      throw new IllegalArgumentException("The size of a JPEG picture must be between 1 and 65535.");
    }
    if (argb.length != (long) width * height) {
      throw new IllegalArgumentException("The number of pixels must be the width times the height.");
    }
    if (dpi <= 0 || !Double.isFinite(dpi)) {
      throw new IllegalArgumentException("The resolution must be positive and finite.");
    }
    final int[] luminance = quantization(LUMINANCE_QUANTIZATION);
    final int[] chrominance = quantization(CHROMINANCE_QUANTIZATION);
    final ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
    marker(jpeg, SOI);
    header(jpeg, (int) Math.min(MAX_SIZE, Math.round(dpi)));
    tables(jpeg, luminance, chrominance);
    frame(jpeg, width, height);
    huffmanTables(jpeg);
    scanHeader(jpeg);
    scan(jpeg, components(argb), width, height, luminance, chrominance);
    marker(jpeg, EOI);
    return jpeg.toByteArray();
  }

  /**
   * Encodes a picture into a stream.
   *
   * @param argb the pixels, {@code width × height} values {@code 0xAARRGGBB}, row by row from the top left.
   * @param width the width of the picture, in pixels, from 1 to {@value #MAX_SIZE}.
   * @param height the height of the picture, in pixels, from 1 to {@value #MAX_SIZE}.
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

  // *******************************************************************************************************************
  // Samples
  // *******************************************************************************************************************

  /**
   * Converts the pixels into the three components Y, Cb and Cr of JFIF, each pixel composed over white first.
   *
   * @param argb the pixels.
   *
   * @return the components: {@code [0]} Y, {@code [1]} Cb, {@code [2]} Cr, one sample per pixel, from 0 to 255.
   */
  static double[][] components(final int[] argb) {
    final double[][] components = new double[COMPONENTS][argb.length];
    for (int index = 0; index < argb.length; index++) {
      final int pixel = argb[index];
      final double alpha = (pixel >>> ALPHA_SHIFT) / (double) MAX_SAMPLE;
      final double white = MAX_SAMPLE * (1 - alpha);
      final double red = ((pixel >> RED_SHIFT) & BYTE) * alpha + white;
      final double green = ((pixel >> BYTE_BITS) & BYTE) * alpha + white;
      final double blue = (pixel & BYTE) * alpha + white;
      for (int component = 0; component < COMPONENTS; component++) {
        final int row = component * COMPONENTS;
        components[component][index] = TO_YCBCR[row] * red + TO_YCBCR[row + 1] * green
                                       + TO_YCBCR[row + BLUE_COLUMN] * blue + YCBCR_OFFSETS[component];
      }
    }
    return components;
  }

  /**
   * Returns a quantization table of the annex K scaled to the {@link #QUALITY} as the Independent JPEG Group does:
   * each value multiplied by {@code 200 - 2 × quality} percent, rounded, kept between 1 and 255.
   *
   * @param base the table of the annex K, row by row.
   *
   * @return the scaled table, row by row.
   */
  static int[] quantization(final int[] base) {
    final int scale = QUALITY_SLOPE * (PERCENT - QUALITY);
    final int[] table = new int[SAMPLES];
    for (int index = 0; index < SAMPLES; index++) {
      table[index] = Math.clamp((base[index] * scale + HALF_PERCENT) / PERCENT, 1, MAX_SAMPLE);
    }
    return table;
  }

  /**
   * Returns the cosines of the discrete cosine transform, with the factors {@code C(u) / 2} ({@code C(0) = 1/√2},
   * {@code C(u) = 1} otherwise), so that a coefficient is the sum of the products of the samples by two cosines.
   *
   * @return the cosines, at {@code [u * 8 + x]}.
   */
  private static double[] cosines() {
    final double[] cosines = new double[SAMPLES];
    for (int u = 0; u < BLOCK; u++) {
      final double factor = (u == 0 ? Math.sqrt(HALF) : 1) * HALF;
      for (int x = 0; x < BLOCK; x++) {
        cosines[u * BLOCK + x] = factor * Math.cos((x + x + 1) * u * Math.PI / PERIOD);
      }
    }
    return cosines;
  }

  /**
   * Transforms and quantizes a block: the samples, shifted by -128, transformed by the discrete cosine transform
   * (first along the rows, then along the columns), divided by the quantization table and rounded.
   *
   * @param samples the 64 samples of the block, row by row.
   * @param table the quantization table, row by row.
   *
   * @return the 64 coefficients, row by row.
   */
  static int[] transform(final double[] samples, final int[] table) {
    final double[] rows = new double[SAMPLES];
    for (int y = 0; y < BLOCK; y++) {
      for (int u = 0; u < BLOCK; u++) {
        double sum = 0;
        for (int x = 0; x < BLOCK; x++) {
          sum += COSINES[u * BLOCK + x] * (samples[y * BLOCK + x] - MIDDLE);
        }
        rows[y * BLOCK + u] = sum;
      }
    }
    final int[] coefficients = new int[SAMPLES];
    for (int v = 0; v < BLOCK; v++) {
      for (int u = 0; u < BLOCK; u++) {
        double sum = 0;
        for (int y = 0; y < BLOCK; y++) {
          sum += COSINES[v * BLOCK + y] * rows[y * BLOCK + u];
        }
        coefficients[v * BLOCK + u] = (int) Math.round(sum / table[v * BLOCK + u]);
      }
    }
    return coefficients;
  }

  // *******************************************************************************************************************
  // Segments
  // *******************************************************************************************************************

  /**
   * Writes a marker: {@code 0xFF} and its code.
   *
   * @param out the file.
   * @param code the code of the marker.
   */
  private static void marker(final ByteArrayOutputStream out, final int code) {
    out.write(BYTE);
    out.write(code);
  }

  /**
   * Writes the start of a segment: its marker and its length, the two bytes of the length included.
   *
   * @param out the file.
   * @param code the code of the marker.
   * @param length the length of the content of the segment, without the length itself.
   */
  private static void segment(final ByteArrayOutputStream out, final int code, final int length) {
    marker(out, code);
    word(out, length + WORD);
  }

  /**
   * Writes a number on two bytes, big-endian.
   *
   * @param out the file.
   * @param value the number, from 0 to 65535.
   */
  private static void word(final ByteArrayOutputStream out, final int value) {
    out.write(value >> BYTE_BITS);
    out.write(value & BYTE);
  }

  /**
   * Writes the segment APP0 of JFIF: version 1.02, the resolution in dots per inch, no thumbnail.
   *
   * @param out the file.
   * @param dpi the resolution, from 1 to 65535.
   */
  private static void header(final ByteArrayOutputStream out, final int dpi) {
    final byte[] identifier = "JFIF\0".getBytes(StandardCharsets.US_ASCII);
    segment(out, APP0, identifier.length + WORD + 1 + WORD + WORD + WORD);
    out.writeBytes(identifier);
    out.write(1);
    out.write(JFIF_MINOR);
    out.write(DOTS_PER_INCH);
    word(out, Math.max(1, dpi));
    word(out, Math.max(1, dpi));
    out.write(0);
    out.write(0);
  }

  /**
   * Writes the segment DQT: the quantization tables of the luminance (0) and of the chrominance (1), in zigzag order.
   *
   * @param out the file.
   * @param luminance the table of the luminance, row by row.
   * @param chrominance the table of the chrominance, row by row.
   */
  private static void tables(final ByteArrayOutputStream out, final int[] luminance, final int[] chrominance) {
    segment(out, DQT, QUANTIZATION_TABLES * (1 + SAMPLES));
    out.write(0);
    for (final int index : ZIGZAG) {
      out.write(luminance[index]);
    }
    out.write(1);
    for (final int index : ZIGZAG) {
      out.write(chrominance[index]);
    }
  }

  /**
   * Writes the segment SOF0: 8 bits, the size, and the three components, the luminance with the table 0, the
   * chrominance with the table 1, none subsampled.
   *
   * @param out the file.
   * @param width the width, in pixels.
   * @param height the height, in pixels.
   */
  private static void frame(final ByteArrayOutputStream out, final int width, final int height) {
    segment(out, SOF0, 1 + WORD + WORD + 1 + COMPONENTS * COMPONENTS);
    out.write(BYTE_BITS);
    word(out, height);
    word(out, width);
    out.write(COMPONENTS);
    for (int component = 0; component < COMPONENTS; component++) {
      out.write(component + 1);
      out.write(NO_SUBSAMPLING);
      out.write(Math.min(component, 1));
    }
  }

  /**
   * Writes the segment DHT: the four Huffman tables of the annex K (DC and AC, luminance 0 and chrominance 1).
   *
   * @param out the file.
   */
  private static void huffmanTables(final ByteArrayOutputStream out) {
    final int length = 4 * (1 + DC_LUMINANCE_BITS.length) + DC_LUMINANCE_VALUES.length
                       + DC_CHROMINANCE_VALUES.length + AC_LUMINANCE_VALUES.length + AC_CHROMINANCE_VALUES.length;
    segment(out, DHT, length);
    huffmanTable(out, 0, DC_LUMINANCE_BITS, DC_LUMINANCE_VALUES);
    huffmanTable(out, AC_CLASS, AC_LUMINANCE_BITS, AC_LUMINANCE_VALUES);
    huffmanTable(out, 1, DC_CHROMINANCE_BITS, DC_CHROMINANCE_VALUES);
    huffmanTable(out, AC_CLASS | 1, AC_CHROMINANCE_BITS, AC_CHROMINANCE_VALUES);
  }

  /**
   * Writes a Huffman table: its class and number, the number of codes of each length, and the values.
   *
   * @param out the file.
   * @param classAndNumber the class (0 for DC, {@code 0x10} for AC) and the number of the table.
   * @param bits the number of codes of each length, 1 to 16 bits.
   * @param values the values, in the order of their codes.
   */
  private static void huffmanTable(final ByteArrayOutputStream out, final int classAndNumber, final int[] bits,
                                   final int[] values) {
    out.write(classAndNumber);
    for (final int count : bits) {
      out.write(count);
    }
    for (final int value : values) {
      out.write(value);
    }
  }

  /**
   * Writes the segment SOS: the three components with their Huffman tables, the whole spectrum, no approximation.
   *
   * @param out the file.
   */
  private static void scanHeader(final ByteArrayOutputStream out) {
    segment(out, SOS, 1 + WORD * COMPONENTS + COMPONENTS);
    out.write(COMPONENTS);
    for (int component = 0; component < COMPONENTS; component++) {
      out.write(component + 1);
      out.write(Math.min(component, 1) * (AC_CLASS + 1));
    }
    out.write(0);
    out.write(LAST_COEFFICIENT);
    out.write(0);
  }

  // *******************************************************************************************************************
  // Entropy coding
  // *******************************************************************************************************************

  /**
   * Writes the coded blocks: the blocks of 8 × 8 pixels from the top left, row by row, each one as its three blocks Y,
   * Cb and Cr; the blocks of the borders repeat the last column and row of the picture.
   *
   * @param out the file.
   * @param components the samples of Y, Cb and Cr.
   * @param width the width of the picture.
   * @param height the height of the picture.
   * @param luminance the quantization table of the luminance.
   * @param chrominance the quantization table of the chrominance.
   */
  private static void scan(final ByteArrayOutputStream out, final double[][] components, final int width,
                           final int height, final int[] luminance, final int[] chrominance) {
    final Coder coder = new Coder(out);
    final Huffman[] dc = {new Huffman(DC_LUMINANCE_BITS, DC_LUMINANCE_VALUES),
                          new Huffman(DC_CHROMINANCE_BITS, DC_CHROMINANCE_VALUES)};
    final Huffman[] ac = {new Huffman(AC_LUMINANCE_BITS, AC_LUMINANCE_VALUES),
                          new Huffman(AC_CHROMINANCE_BITS, AC_CHROMINANCE_VALUES)};
    final int[][] tables = {luminance, chrominance};
    final int[] previous = new int[COMPONENTS];
    final double[] samples = new double[SAMPLES];
    for (int top = 0; top < height; top += BLOCK) {
      for (int left = 0; left < width; left += BLOCK) {
        for (int component = 0; component < COMPONENTS; component++) {
          for (int y = 0; y < BLOCK; y++) {
            final int row = Math.min(top + y, height - 1) * width;
            for (int x = 0; x < BLOCK; x++) {
              samples[y * BLOCK + x] = components[component][row + Math.min(left + x, width - 1)];
            }
          }
          final int kind = Math.min(component, 1);
          final int[] coefficients = transform(samples, tables[kind]);
          encodeBlock(coder, coefficients, previous[component], dc[kind], ac[kind]);
          previous[component] = coefficients[0];
        }
      }
    }
    coder.flush();
  }

  /**
   * Codes a block: the difference of its DC coefficient with the previous one, then its AC coefficients in zigzag
   * order, each value that is not zero as the run of zeros before it and its size, runs longer than 15 split by the
   * symbol {@link #ZERO_RUN}, the final zeros replaced by {@link #END_OF_BLOCK}.
   *
   * @param coder the coder of the bits.
   * @param coefficients the 64 quantized coefficients, row by row.
   * @param previous the DC coefficient of the previous block of the component, 0 for the first one.
   * @param dc the Huffman table of the DC coefficients.
   * @param ac the Huffman table of the AC coefficients.
   */
  static void encodeBlock(final Coder coder, final int[] coefficients, final int previous, final Huffman dc,
                          final Huffman ac) {
    final int difference = coefficients[0] - previous;
    final int size = size(difference);
    dc.write(coder, size);
    coder.write(amplitude(difference, size), size);
    int run = 0;
    for (int k = 1; k < SAMPLES; k++) {
      final int value = coefficients[ZIGZAG[k]];
      if (value == 0) {
        run++;
        continue;
      }
      while (run > LONGEST_RUN) {
        ac.write(coder, ZERO_RUN);
        run -= LONGEST_RUN + 1;
      }
      final int bits = size(value);
      ac.write(coder, (run << RUN_SHIFT) | bits);
      coder.write(amplitude(value, bits), bits);
      run = 0;
    }
    if (run > 0) {
      ac.write(coder, END_OF_BLOCK);
    }
  }

  /**
   * Returns the size of a value: the number of bits of its magnitude, 0 for 0.
   *
   * @param value the value.
   *
   * @return the size, from 0 to 15.
   */
  static int size(final int value) {
    return Integer.SIZE - Integer.numberOfLeadingZeros(Math.abs(value));
  }

  /**
   * Returns the bits of a value of a size: the value itself when positive, its complement to one otherwise.
   *
   * @param value the value.
   * @param size its size.
   *
   * @return the {@code size} low bits that code the value.
   */
  static int amplitude(final int value, final int size) {
    return (value < 0) ? (value + (1 << size) - 1) : value;
  }

  // *******************************************************************************************************************
  // Inner types
  // *******************************************************************************************************************

  /**
   * A Huffman table: the code and its length for each value, built from the number of codes of each length as T.81
   * (annex C) does, the codes of a length following those of the shorter lengths.
   *
   * <p>Immutable once built.</p>
   */
  static final class Huffman {

    /** The number of values a symbol can take. */
    private static final int SYMBOLS = 256;

    /** The code of each value. */
    private final int[] codes = new int[SYMBOLS];
    /** The length of the code of each value, in bits. */
    private final int[] lengths = new int[SYMBOLS];

    /**
     * Builds a table.
     *
     * @param bits the number of codes of each length, 1 to 16 bits.
     * @param values the values, in the order of their codes.
     */
    Huffman(final int[] bits, final int[] values) {
      int code = 0;
      int index = 0;
      for (int length = 1; length <= bits.length; length++) {
        for (int count = 0; count < bits[length - 1]; count++) {
          codes[values[index]] = code;
          lengths[values[index]] = length;
          code++;
          index++;
        }
        code <<= 1;
      }
    }

    /**
     * Writes the code of a value.
     *
     * @param coder the coder of the bits.
     * @param value the value, one of the table.
     */
    void write(final Coder coder, final int value) {
      coder.write(codes[value], lengths[value]);
    }

  }

  /**
   * The coder of the bits of the coded data: the bits are gathered into bytes, from the most significant one; each
   * byte {@code 0xFF} is followed by a byte {@code 0x00}, and the last byte is completed with bits 1.
   *
   * <p>Not thread-safe.</p>
   */
  static final class Coder {

    /** The file. */
    private final ByteArrayOutputStream out;
    /** The bits not written yet, in the low bits. */
    private int buffer;
    /** The number of bits in the buffer, below 8 between two writes. */
    private int count;

    /**
     * Creates a coder.
     *
     * @param out the file.
     */
    Coder(final ByteArrayOutputStream out) {
      this.out = out;
    }

    /**
     * Writes bits.
     *
     * @param bits the bits, in the low bits.
     * @param length the number of bits, from 0 to 16.
     */
    void write(final int bits, final int length) {
      buffer = (buffer << length) | (bits & ((1 << length) - 1));
      count += length;
      while (count >= BYTE_BITS) {
        count -= BYTE_BITS;
        final int value = (buffer >> count) & BYTE;
        out.write(value);
        if (value == BYTE) {
          out.write(0);
        }
      }
      buffer &= (1 << count) - 1;
    }

    /**
     * Completes the last byte with bits 1.
     */
    void flush() {
      write((1 << BYTE_BITS) - 1, (BYTE_BITS - count) % BYTE_BITS);
    }

  }

}
