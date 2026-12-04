package ch.heig.sipa.slyum.model.uml14;

/**
 * A member of a classifier: an attribute, a method or a literal of an enumeration. A member has no identity of its
 * own: it is identified by its place in its classifier, and its changes are reported as changes of its classifier.
 *
 * <p>Not thread-safe, as its model.</p>
 */
@SuppressWarnings({"java:S118", "java:S1694"})
public abstract sealed class Member permits Attribute, Method, EnumValue {

  /** The classifier holding the member, or {@code null} while it is not added. */
  private Entity owner;

  /**
   * Creates a member not yet added to a classifier.
   */
  Member() {
    // A new member has no owner until it is added to a classifier.
  }

  /**
   * Returns the classifier holding the member.
   *
   * @return the classifier, or {@code null} while the member is not added.
   */
  public final Entity getOwner() {
    return owner;
  }

  /**
   * Attaches the member to its classifier, or detaches it.
   *
   * @param newOwner the classifier, or {@code null} when the member is removed.
   */
  final void setOwner(final Entity newOwner) {
    this.owner = newOwner;
  }

  /**
   * Reports a change of the member as a change of its classifier.
   */
  final void changed() {
    if (owner != null) {
      owner.changed();
    }
  }

}
