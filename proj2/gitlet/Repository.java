package gitlet;

import jdk.jshell.execution.Util;
import java.io.File;
import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.*;

import static gitlet.Utils.*;

/** Represents a gitlet repository.
 *  TODO: It's a good idea to give a description here of what else this Class
 *  does at a high level.
 *
 *  @author Gan
 */
public class Repository {

    /** The current working directory. */
    public static final File CWD = new File(System.getProperty("user.dir"));
    /** The .gitlet directory. */
    public static final File GITLET_DIR = join(CWD, ".gitlet");
    /** The commits directory */
    public static final File COMMITS = join(GITLET_DIR, "commits");
    /** The blobs directory */
    public static final File BLOBS = join(GITLET_DIR, "blobs");
    /** The staging directory */
    public static final File STAGING = join(GITLET_DIR, "staging");
    /** The HEAD pointer */
    public static final File HEAD = join(GITLET_DIR, "HEAD");
    /** The branches directory */
    public static final File BRANCHES = join(GITLET_DIR, "branches");
    /** formal print time */
    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("EEE MMM d HH:mm:ss yyyy Z", Locale.US);

    /** initialize */
    public static void initialize() {
        /* if has been initialized, exit*/
        if (GITLET_DIR.isDirectory()) {
            System.out.println("A Gitlet version-control system already exists in the current directory.");
            System.exit(0);
        }

        GITLET_DIR.mkdirs();
        COMMITS.mkdirs();
        BLOBS.mkdirs();
        BRANCHES.mkdirs();
        Commit initialCommit = Commit.initialCommit();
        String initialCommitID = initialCommit.getId();
        Utils.writeObject(Utils.join(COMMITS, initialCommitID), initialCommit);
        Utils.writeContents(Utils.join(BRANCHES, "master"), initialCommitID);
        Utils.writeContents(HEAD, "master");
        Utils.writeObject(STAGING, new StagingArea());
    }

    /** get current Commit */
    private static Commit getHeadCommit() {
        String branch = Utils.readContentsAsString(HEAD);
        String id = Utils.readContentsAsString(Utils.join(BRANCHES, branch));
        return Utils.readObject(Utils.join(COMMITS, id), Commit.class);
    }

    /** add <fileName> into stagingAdditionArea */
    public static void add(String fileName) {
        /* if no such file, exit*/
        File source = new File(fileName);
        if (!source.isFile()) {
            System.out.println("File does not exist.");
            System.exit(0);
        }

        /* get file's contents and id*/
        byte[] sourceContents = Utils.readContents(source);
        String sourceId = Utils.sha1(sourceContents);

        /* modify directory BLOBS*/
        File blobFile = Utils.join(BLOBS, sourceId);
        if (!blobFile.exists()) {
            Utils.writeContents(blobFile, sourceContents);
        }

        /*get staging area*/
        StagingArea s = Utils.readObject(STAGING, StagingArea.class);

        /* get head commit and blobs */
        Commit headCommit = getHeadCommit();
        TreeMap<String, String> headBlobs = headCommit.getBlobs();

        /* modify stagingAdditionArea */
        if (headBlobs != null &&  sourceId.equals(headBlobs.get(fileName))) {
            s.unstageAddition(fileName);
        } else {
            s.stageForAddition(fileName, sourceId);
        }

        /* modify stagingRemovalArea */
        if (s.isStagedForRemoval(fileName)) {
            s.unstageRemoval(fileName);
        }

        /*write in staging area*/
        Utils.writeObject(STAGING, s);
    }

    /** commit */
    public static void commit(String message) {
        /* every commit needs a message*/
        if (message == null) {
            System.out.println("Please enter a commit message.");
            System.exit(0);
        }

        /* get head commit and its id and blobs */
        Commit headCommit = getHeadCommit();
        String headId = headCommit.getId();
        TreeMap<String, String> headBlobs = headCommit.getBlobs();

        /* new commit's blobs which inherits from its parent a.k.a. head commit */
        TreeMap<String, String> newBlobs = new TreeMap<>();
        if (headBlobs != null) {
            newBlobs = new TreeMap<>(headBlobs);
        }

        /*get staging area, stagingAdditionArea and stagingRemovalArea*/
        StagingArea s = Utils.readObject(STAGING, StagingArea.class);
        TreeMap<String, String> additionArea = s.getAdditions();
        TreeSet<String> removalArea = s.getRemovals();

        /* modify new blobs according to staging area, exit if no changes in staging area*/
        if (additionArea.isEmpty() && removalArea.isEmpty()) {
            System.out.println("No changes added to the commit.");
            System.exit(0);
        }
        for (Map.Entry<String, String> e : additionArea.entrySet()) {
            newBlobs.put(e.getKey(), e.getValue());
        }
        for (String f : removalArea) {
            newBlobs.remove(f);
        }

        /*clear staging area*/
        additionArea.clear();
        removalArea.clear();

        /*write in staging area*/
        Utils.writeObject(STAGING, s);

        /* new commit and its id */
        Commit newCommit = new Commit(message, new Date(), newBlobs, headId, null);
        String newId = newCommit.getId();

        /* modify file HEAD */
        String branch = Utils.readContentsAsString(HEAD);
        Utils.writeContents(Utils.join(BRANCHES, branch), newId);

        /* modify directory COMMITS*/
        File commitFile = Utils.join(COMMITS, newId);
        Utils.writeContents(commitFile, Utils.serialize(newCommit));
    }

    /** remove <fileName> from staging area or commit */
    public static void remove(String fileName) {
        /* get file's contents */
        File source = Utils.join(CWD, fileName);

        /*get staging area*/
        StagingArea s = Utils.readObject(STAGING, StagingArea.class);

        /* get head commit and blobs */
        Commit headCommit = getHeadCommit();
        TreeMap<String, String> headBlobs = headCommit.getBlobs();

        /* No reason to remove the file and exit */
        if (!s.isStagedForAddition(fileName) && !headBlobs.containsKey(fileName)) {
            System.out.println("No reason to remove the file.");
            System.exit(0);
        }

        if (s.isStagedForAddition(fileName)) {
            s.unstageAddition(fileName);
        }

        if (headBlobs.containsKey(fileName)) {
            s.stageForRemoval(fileName);
            if (source.exists()) {
                source.delete();
            }
        }
    }

    /** list all commits in current branch */
    public static void log() {
        /* get head commit*/
        Commit currentCommit = getHeadCommit();

        Commit parentCommit = null;

        while (currentCommit != null) {
            /* get parent and second parent, and their ids */
            String parentCommitId = currentCommit.getParent();
            String secondParentCommitId = currentCommit.getSecondParent();
            if (parentCommitId != null) {
                parentCommit = Utils.readObject(Utils.join(COMMITS, parentCommitId), Commit.class);
            }

            System.out.println("===");
            String currentId = currentCommit.getId();
            System.out.println("commit " + currentId);

            /* if has been merged */
            if (parentCommitId != null && secondParentCommitId != null) {
                System.out.println("merge: " + parentCommitId.substring(0, 6) + " " +secondParentCommitId.substring(0, 6));
            }

            Date timestamp = currentCommit.getTimestamp();
            System.out.println("Date: " + DATE_FMT.format(timestamp));
            String message = currentCommit.getMessage();
            System.out.println(message);
            System.out.println();

            currentCommit = parentCommit;
        }
    }

















}
