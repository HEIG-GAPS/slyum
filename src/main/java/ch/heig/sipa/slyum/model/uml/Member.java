package ch.heig.sipa.slyum.model.uml;

/**
 * A member of a classifier: a property (an attribute, or an end of an association), an operation, a reception of a
 * class or a literal of an enumeration. A member has no identity of its own: it is identified by its place in its
 * classifier (or in its association, for an end), and its changes are reported as changes of its classifier (or of
 * its association).
 *
 * <p>Not thread-safe, as its model.</p>
 */
@SuppressWarnings({"java:S118", "java:S1694"})
public abstract sealed class Member permits Property, Operation, Reception, EnumerationLiteral {

  /** The classifier holding the member, or {@code null} while it is not added. */
  private Classifier owner;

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
  public final Classifier getOwner() {
    return owner;
  }

  /**
   * Attaches the member to its classifier, or detaches it.
   *
   * @param newOwner the classifier, or {@code null} when the member is removed.
   */
  final void setOwner(final Classifier newOwner) {
    this.owner = newOwner;
  }

  /**
   * Reports a change of the member as a change of its classifier; an association end reports it as a change of its
   * association ({@link Property}).
   */
  void changed() {
    if (owner != null) {
      owner.changed();
    }
  }

}
