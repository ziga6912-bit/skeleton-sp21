package gitlet;

import java.io.Serializable;
import java.util.Date;
import java.util.TreeMap;

/** Represents a gitlet commit object.
 *  Commit class
 *
 *  @author sh Gan
 */
public class Commit implements Serializable {

    /** The message of this Commit. */
    private String message;
    /** Committing time */
    private Date timestamp;
    /** A map from blob's name to blob's id*/
    private TreeMap<String, String> blobs;
    /** Parent's id*/
    private String parent;
    /** Second Parent's id*/
    private String secondParent;
    /** Commit's id(its Hash value after serializing), id should not be serialized*/
    private transient String id;

    /** constructor */
    public Commit(String m, Date t, TreeMap<String, String> b, String p, String sp) {
        this.message = m;
        this.timestamp = t;
        this.blobs = b;
        this.parent = p;
        this.secondParent = sp;
    }

    /** overloading the constructor Commit for initialCommit*/
    public static Commit initialCommit() {
        return new Commit("initial commit", new Date(0), new TreeMap<>(), null, null);
    }

    /** return commit's id*/
    public String getId() {
        if (id == null) {
            return Utils.sha1(Utils.serialize(this));
        }
        return id;
    }

    /** return commit's blobs */
    public TreeMap<String, String> getBlobs() {
        return blobs;
    }

    /** get commit's parent */
    public String getParent() {
        return parent;
    }

    /** get second parent */
    public String getSecondParent() {
        return secondParent;
    }

    /** get commit's committing time */
    public Date getTimestamp() {
        return timestamp;
    }

    /** get commit's message */
    public String getMessage() {
        return message;
    }
}
