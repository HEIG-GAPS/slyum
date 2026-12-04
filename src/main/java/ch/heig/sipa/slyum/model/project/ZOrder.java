package ch.heig.sipa.slyum.model.project;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A change of the order in which the classifiers of a diagram are drawn, as "Move top", "Up", "Down" and "Move bottom"
 * of Slyum 5.x: the element drawn last is on top of the others, and is found first by a click.
 *
 * <p>The elements moved keep their order among themselves. {@link #FRONT} and {@link #BACK} move them past every
 * other element; {@link #FORWARD} and {@link #BACKWARD} move each group of consecutive elements moved past one other
 * element, the elements already at the top (or at the bottom) staying there.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum ZOrder {

  /** On top of every other element. */
  FRONT,

  /** One step up: past the next element that is not moved. */
  FORWARD,

  /** One step down: past the previous element that is not moved. */
  BACKWARD,

  /** Under every other element. */
  BACK;

  /** The number of neighbouring elements exchanged by a step: the last pair starts at the size minus it. */
  private static final int PAIR = 2;

  /**
   * Returns an order of drawing with some elements moved.
   *
   * @param order the elements, from the bottom (drawn first) to the top (drawn last).
   * @param moved the elements moved; the others, and those not in the order, are ignored.
   * @param <T> the type of the elements.
   *
   * @return a new list with the same elements in the new order.
   */
  public <T> List<T> apply(final List<T> order, final Set<T> moved) {
    final List<T> result = new ArrayList<>(order);
    switch (this) {
      case FRONT -> {
        result.removeIf(moved::contains);
        result.addAll(order.stream().filter(moved::contains).toList());
      }
      case BACK -> {
        result.removeIf(moved::contains);
        result.addAll(0, order.stream().filter(moved::contains).toList());
      }
      case FORWARD -> {
        for (int index = result.size() - PAIR; index >= 0; index--) {
          swapIfPassing(result, moved, index);
        }
      }
      default -> {
        for (int index = 1; index < result.size(); index++) {
          swapIfPassing(result, moved, index - 1);
        }
      }
    }
    return result;
  }

  /**
   * Exchanges two neighbouring elements when the one moved in the direction of this order would pass the other one,
   * which is not moved: upwards, the element at {@code index} passes the one above it; downwards, the element at
   * {@code index + 1} passes the one below it.
   *
   * @param list the list changed.
   * @param moved the elements moved.
   * @param index the position of the lower element of the pair.
   * @param <T> the type of the elements.
   */
  private <T> void swapIfPassing(final List<T> list, final Set<T> moved, final int index) {
    final T lower = list.get(index);
    final T upper = list.get(index + 1);
    final boolean passes = (this == FORWARD) ? (moved.contains(lower) && !moved.contains(upper))
                                             : (moved.contains(upper) && !moved.contains(lower));
    if (passes) {
      list.set(index, upper);
      list.set(index + 1, lower);
    }
  }

}
