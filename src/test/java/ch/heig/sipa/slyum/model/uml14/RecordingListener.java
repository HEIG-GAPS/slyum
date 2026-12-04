package ch.heig.sipa.slyum.model.uml14;

import java.util.ArrayList;
import java.util.List;

/**
 * A listener of a model that records the events it receives, for the tests.
 */
final class RecordingListener implements ModelListener {

  /** The prefix of an addition. */
  static final String ADDED = "added ";
  /** The prefix of a removal. */
  static final String REMOVED = "removed ";
  /** The prefix of a change. */
  static final String CHANGED = "changed ";

  /** The events received, as a prefix followed by the identifier of the element. */
  private final List<String> events = new ArrayList<>();

  /**
   * Records an addition.
   *
   * @param element the element added.
   */
  @Override
  public void elementAdded(final UmlElement element) {
    events.add(ADDED + element.getId());
  }

  /**
   * Records a removal.
   *
   * @param element the element removed.
   */
  @Override
  public void elementRemoved(final UmlElement element) {
    events.add(REMOVED + element.getId());
  }

  /**
   * Records a change.
   *
   * @param element the element changed.
   */
  @Override
  public void elementChanged(final UmlElement element) {
    events.add(CHANGED + element.getId());
  }

  /**
   * Returns the events received, then forgets them.
   *
   * @return the events, in order.
   */
  List<String> take() {
    final List<String> taken = List.copyOf(events);
    events.clear();
    return taken;
  }

  /**
   * Returns the event of a change of an element.
   *
   * @param element the element.
   *
   * @return the event.
   */
  static String changed(final UmlElement element) {
    return CHANGED + element.getId();
  }

}
