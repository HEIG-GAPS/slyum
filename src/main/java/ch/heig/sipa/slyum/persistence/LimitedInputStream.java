package ch.heig.sipa.slyum.persistence;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * A stream that stops after a number of bytes, telling whether the limit was reached: {@link XmlNode} reads the
 * documents through it, so that a document longer than its limit is rejected as too large.
 *
 * <p>Algorithm: each read asks the wrapped stream for at most one byte more than the bytes that remain; reading that
 * extra byte marks the limit as exceeded and fails.</p>
 *
 * <p>Not thread-safe, as the stream it wraps.</p>
 */
@SuppressWarnings("java:S1162")
final class LimitedInputStream extends FilterInputStream {

  /** The number of bytes that can still be read. */
  private long remaining;
  /** {@code true} once a read went beyond the limit. */
  private boolean exceeded;

  /**
   * Wraps a stream.
   *
   * @param in the stream.
   * @param limit the largest number of bytes read.
   */
  LimitedInputStream(final InputStream in, final long limit) {
    super(in);
    remaining = limit;
  }

  /**
   * Reads a byte, or fails beyond the limit.
   *
   * @return the byte, or -1 at the end.
   *
   * @throws IOException if the limit is exceeded or the stream fails.
   */
  @Override
  public int read() throws IOException {
    final byte[] single = new byte[1];
    final int read = read(single, 0, 1);
    return (read < 0) ? read : Byte.toUnsignedInt(single[0]);
  }

  /**
   * Reads bytes, or fails beyond the limit.
   *
   * @param buffer receives the bytes.
   * @param offset the first position written.
   * @param length the largest number of bytes read.
   *
   * @return the number of bytes read, or -1 at the end.
   *
   * @throws IOException if the limit is exceeded or the stream fails.
   */
  @Override
  public int read(final byte[] buffer, final int offset, final int length) throws IOException {
    final int read = super.read(buffer, offset, (int) Math.min(length, remaining + 1));
    if (read > 0) {
      remaining -= read;
      if (remaining < 0) {
        exceeded = true;
        throw new IOException("The file is too large.");
      }
    }
    return read;
  }

  /**
   * Tells whether the limit was exceeded.
   *
   * @return {@code true} once a read went beyond the limit.
   */
  boolean exceeded() {
    return exceeded;
  }

}
