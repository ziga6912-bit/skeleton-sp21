package gitlet;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import static gitlet.Utils.*;

/** Represents a gitlet repository.
 *  provide methods for Main.Java
 *
 *  @author sh Gan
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
    /** formally print time */
    private static final SimpleDateFormat DATE_FMT =
            new SimpleDateFormat("EEE MMM d HH:mm:ss yyyy Z", Locale.US);

    /** initialize */
    public static void initialize() {
        /* if has been initialized, exit*/
        if (GITLET_DIR.isDirectory()) {
            System.out.println("A Gitlet version-control system "
                    + "already exists in the current directory.");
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

    /** get headCommit */
    private static Commit getHeadCommit() {
        String branch = Utils.readContentsAsString(HEAD);
        String id = Utils.readContentsAsString(Utils.join(BRANCHES, branch));
        return getCommitById(id);
    }

    /** get commit by id */
    private static Commit getCommitById(String id) {
        if (id != null) {
            File source = Utils.join(COMMITS, id);
            if (source.exists()) {
                return Utils.readObject(source, Commit.class);
            }
        }
        return null;
    }

    /** get contents by blob id */
    private static byte[] getContentsByBlobId(String id) {
        if (id != null) {
            return Utils.readContents(Utils.join(BLOBS, id));
        }
        return null;
    }

    /** get CWD files */
    private static List<String> getCwdFiles() {
        List<String> files = Utils.plainFilenamesIn(CWD);
        if (files == null) {
            files = new ArrayList<>();
        }
        return new ArrayList<>(files);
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
    public static void commit(String message, String secondParent) {
        /* every commit needs a message*/
        if (message.trim().isEmpty()) {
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
        s.clear();

        /*write in staging area*/
        Utils.writeObject(STAGING, s);

        /* new commit and its id */
        Commit newCommit = new Commit(message, new Date(), newBlobs, headId, secondParent);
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
        /* get file */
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

        /* write in staging area */
        Utils.writeObject(STAGING, s);
    }

    /** list all commits in current branch */
    public static void log() {
        /* get head commit id */
        String currentCommitId = getHeadCommit().getId();

        while (currentCommitId != null) {
            logHelper(currentCommitId);
            Commit currentCommit = getCommitById(currentCommitId);
            currentCommitId = currentCommit.getParent();
        }
    }

    private static void logHelper(String commitId) {
        if (commitId == null) {
            return;
        }

        /* get commit */
        Commit commit = getCommitById(commitId);

        /* get parent and second parent's ids */
        String parentCommitId = commit.getParent();
        String secondParentCommitId = commit.getSecondParent();

        System.out.println("===");
        String currentId = commit.getId();
        System.out.println("commit " + currentId);

        /* if has been merged */
        if (parentCommitId != null && secondParentCommitId != null) {
            System.out.println("Merge: " + parentCommitId.substring(0, 7)
                    + " " + secondParentCommitId.substring(0, 7));
        }

        Date timestamp = commit.getTimestamp();
        System.out.println("Date: " + DATE_FMT.format(timestamp));
        String message = commit.getMessage();
        System.out.println(message);
        System.out.println();
    }

    /** list all commits regardless of order */
    public static void globalLog() {
        List<String> allCommitIds = Utils.plainFilenamesIn(COMMITS);
        for (String commitId : allCommitIds) {
            logHelper(commitId);
        }
    }

    /** print commit's id if commit's message equal giving message */
    public static void find(String message) {
        boolean existence = false;
        List<String> allCommitIds = Utils.plainFilenamesIn(COMMITS);
        for (String commitId : allCommitIds) {
            /* get commit and its message and id */
            Commit commit = getCommitById(commitId);
            String commitMessage = commit.getMessage();
            String id = commit.getId();

            if (commitMessage.equals(message)) {
                System.out.println(id);
                existence = true;
            }
        }

        /* no such commits exist */
        if (!existence) {
            System.out.println("Found no commit with that message.");
            System.exit(0);
        }
    }

    public static void status() {
        /* modified and unstaged files */
        TreeSet<String> mbnsFile = new TreeSet<>();
        /* untracked files */
        List<String> candidates = getCwdFiles();
        /* get head blobs */
        TreeMap<String, String> headBlobs = getHeadCommit().getBlobs();
        /* get all branches by String order */
        List<String> branches = Utils.plainFilenamesIn(BRANCHES);
        /* get HEAD */
        String headBranch = Utils.readContentsAsString(HEAD);
        System.out.println("=== Branches ===");
        for (String branch : branches) {
            if (branch.equals(headBranch)) {
                System.out.println("*" + branch);
            } else {
                System.out.println(branch);
            }
        }
        System.out.println();
        /* get staging area, stagingAdditionArea and stagingRemovalArea */
        StagingArea s = Utils.readObject(STAGING, StagingArea.class);
        TreeMap<String, String> additionArea = s.getAdditions();
        TreeSet<String> removalArea = s.getRemovals();
        System.out.println("=== Staged Files ===");
        for (String name : additionArea.keySet()) {
            System.out.println(name);
            /* delete files tracked by stagingAdditionArea */
            candidates.remove(name);
            /* Staged for addition, but with different contents than in the working directory
             or be deleted in directory */
            String stagedId = additionArea.get(name);
            File source = Utils.join(CWD, name);
            if (source.exists()) {
                String cwdId = Utils.sha1(Utils.readContents(source));
                if (!stagedId.equals(cwdId)) {
                    mbnsFile.add(name + " (modified)");
                }
            } else {
                mbnsFile.add(name + " (deleted)");
            }
        }
        System.out.println();
        System.out.println("=== Removed Files ===");
        for (String name : removalArea) {
            System.out.println(name);
        }
        System.out.println();
        for (String name : headBlobs.keySet()) {
            /* delete files tracked by commit */
            candidates.remove(name);
            String commitBlobId = headBlobs.get(name);
            File source = Utils.join(CWD, name);
            if (source.exists()) {
                String cwdId = Utils.sha1(Utils.readContents(source));
                /* Tracked in the current commit,
                changed in the working directory, but not staged */
                if (!commitBlobId.equals(cwdId) && !s.isStagedForAddition(name)
                        && !s.isStagedForRemoval(name)) {
                    mbnsFile.add(name + " (modified)");
                }
            } else {
                /* Not staged for removal, but tracked in the current commit
                 and deleted from the working directory */
                if (!s.isStagedForRemoval(name)) {
                    mbnsFile.add(name + " (deleted)");
                }
            }
        }
        System.out.println("=== Modifications Not Staged For Commit ===");
        for (String file : mbnsFile) {
            System.out.println(file);
        }
        System.out.println();
        System.out.println("=== Untracked Files ===");
        for (String file : candidates) {
            System.out.println(file);
        }
        System.out.println();
    }

    /** get <fileName> in head commit */
    public static void checkout(String fileName) {
        /* get head commit id */
        String headCommitId = getHeadCommit().getId();

        checkout(headCommitId, fileName);
    }

    /** get <fileName> in particular commit */
    public static void checkout(String commitId, String fileName) {
        /* find out full id if id is abbreviated */
        if (commitId.length() < 40) {
            List<String> allCommitIds = Utils.plainFilenamesIn(COMMITS);
            for (String id : allCommitIds) {
                if (commitId.equals(id.substring(0, commitId.length()))) {
                    commitId = id;
                    break;
                }
            }
        }

        /* get commit and blobs. if commit does not exist, exit */
        Commit commit = getCommitById(commitId);
        if (commit == null) {
            System.out.println("No commit with that id exists.");
            System.exit(0);
        }
        TreeMap<String, String> blobs = commit.getBlobs();

        /* if <fileName> does not exist in commit, exit */
        if (blobs == null || !blobs.containsKey(fileName)) {
            System.out.println("File does not exist in that commit.");
            System.exit(0);
        }

        /* get contents */
        String blobId = blobs.get(fileName);
        byte[] contents = getContentsByBlobId(blobId);

        File source = Utils.join(CWD, fileName);
        Utils.writeContents(source, contents);
    }

    /** check out branch */
    public static void checkoutBranch(String branch) {
        /* get branch */
        File source = Utils.join(BRANCHES, branch);

        /* get current branch */
        String currentBranch = Utils.readContentsAsString(HEAD);

        /* if no such branch exists, exit */
        if (!source.exists()) {
            System.out.println("No such branch exists.");
            System.exit(0);
        }

        /* if branch is current branch, exit */
        if (branch.equals(currentBranch)) {
            System.out.println("No need to checkout the current branch.");
            System.exit(0);
        }

        /* get branch commit, HeadCommit and their blobs */
        String branchCommitID = Utils.readContentsAsString(source);
        Commit branchCommit = getCommitById(branchCommitID);
        Commit headCommit = getHeadCommit();
        TreeMap<String, String> branchCommitBlobs = branchCommit.getBlobs();
        TreeMap<String, String> headCommitBlobs = headCommit.getBlobs();

        /* get CWD files */
        List<String> cwdFiles = getCwdFiles();

        /* If a working file is untracked in the current branch
        and would be overwritten by the checkout, exit */
        for (String file : cwdFiles) {
            if (!headCommitBlobs.containsKey(file) && branchCommitBlobs.containsKey(file)) {
                System.out.println("There is an untracked file in the way; "
                        + "delete it, or add and commit it first.");
                System.exit(0);
            }

            /* Any files that are tracked in the current branch
            but are not present in the checked-out branch are deleted */
            if (headCommitBlobs.containsKey(file) && !branchCommitBlobs.containsKey(file)) {
                Utils.join(CWD, file).delete();
            }
        }

        /* get all files in branch commit and put they in  CWD */
        for (String file : branchCommitBlobs.keySet()) {
            byte[] fileContents = getContentsByBlobId(branchCommitBlobs.get(file));
            Utils.writeContents(Utils.join(CWD, file), fileContents);
        }

        /* change HEAD */
        Utils.writeContents(HEAD, branch);

        /* clear staging area */
        StagingArea s = Utils.readObject(STAGING, StagingArea.class);
        s.clear();
        Utils.writeObject(STAGING, s);
    }

    /** create a new branch */
    public static void branch(String branchName) {
        /* if branchName exists, exit */
        File source = Utils.join(BRANCHES, branchName);
        if (source.exists()) {
            System.out.println("A branch with that name already exists.");
            System.exit(0);
        }

        /* get head commit id*/
        String id = getHeadCommit().getId();

        Utils.writeContents(source, id);
    }

    /** remove giving branch */
    public static void rmBranch(String branchName) {
        /* if branchName exists, exit */
        File source = Utils.join(BRANCHES, branchName);
        if (!source.exists()) {
            System.out.println("A branch with that name does not exist.");
            System.exit(0);
        }

        /* get current branch */
        String currentBranch = Utils.readContentsAsString(HEAD);

        /* if branch is current branch, exit */
        if (branchName.equals(currentBranch)) {
            System.out.println("Cannot remove the current branch.");
            System.exit(0);
        }

        source.delete();
    }

    public static void reset(String id) {
        /* find out full id if id is abbreviated */
        if (id.length() < 40) {
            List<String> allCommitIds = Utils.plainFilenamesIn(COMMITS);
            for (String commitId : allCommitIds) {
                if (id.equals(commitId.substring(0, id.length()))) {
                    id = commitId;
                    break;
                }
            }
        }

        /* get staging area */
        StagingArea s = Utils.readObject(STAGING, StagingArea.class);

        /* get commit's blobs */
        Commit branchCommit = getCommitById(id);
        if (branchCommit == null) {
            System.out.println("No commit with that id exists.");
            System.exit(0);
        }
        TreeMap<String, String> branchCommitBlobs = branchCommit.getBlobs();

        /* get current commit's blobs */
        TreeMap<String, String> currentCommitBlobs = getHeadCommit().getBlobs();

        /* get CWD files */
        List<String> cwdFiles = getCwdFiles();

        /* If a working file is untracked in the current branch
         and would be overwritten by the reset, exit */
        for (String file : cwdFiles) {
            if (branchCommitBlobs.containsKey(file) && !currentCommitBlobs.containsKey(file)) {
                System.out.println("There is an untracked file in the way; "
                        + "delete it, or add and commit it first.");
                System.exit(0);
            }

            /* Removes tracked files that are not present in that commit. */
            if (!branchCommitBlobs.containsKey(file) && currentCommitBlobs.containsKey(file)) {
                join(CWD, file).delete();
            }
        }

        for (String fileName : branchCommitBlobs.keySet()) {
            checkout(id, fileName);
        }

        /* change HEAD */
        String branch = readContentsAsString(HEAD);
        writeContents(join(BRANCHES, branch), id);

        /* clear staging area */
        s.clear();
        Utils.writeObject(STAGING, s);
    }

    /** merge giving branch into current branch */
    public static void merge(String branchName) {
        boolean conflict = false; /* conflict */
        File source = Utils.join(BRANCHES, branchName);
        if (!source.exists()) { /* if giving branch does not exist, exit */
            System.out.println("A branch with that name does not exist.");
            System.exit(0);
        }
        StagingArea s = Utils.readObject(STAGING, StagingArea.class);
        String currentBranch = Utils.readContentsAsString(HEAD);
        /* get current commit, branch commit and their blobs */
        Commit currentCommit = getHeadCommit();
        String branchCommitId = Utils.readContentsAsString(Utils.join(BRANCHES, branchName));
        Commit branchCommit = getCommitById(branchCommitId);
        TreeMap<String, String> currentCommitBlobs = currentCommit.getBlobs();
        TreeMap<String, String> branchCommitBlobs = branchCommit.getBlobs();
        /* get split point and its blobs and id */
        Commit splitPoint = getSplitPoint(branchName);
        TreeMap<String, String> splitPointBlobs = new TreeMap<>();
        if (splitPoint != null) {
            splitPointBlobs = splitPoint.getBlobs();
        }
        checkMergePreconditions(branchName);
        for (String file : splitPointBlobs.keySet()) { /* files in split point */
            File fileSource = new File(file); /* get file source */
            /* files do not be modified in current commit  */
            if (eq(file, currentCommitBlobs, splitPointBlobs)) {
                if (!branchCommitBlobs.containsKey(file)) { /* files delete in branch commit */
                    s.stageForRemoval(file);
                    fileSource.delete();
                }
                /* files which modified in branch commit */
                if (!eq(file, splitPointBlobs, branchCommitBlobs)) {
                    if (getContentsByBlobId(branchCommitBlobs.get(file)) != null) {
                        Utils.writeContents(fileSource,
                                getContentsByBlobId(branchCommitBlobs.get(file)));
                    }
                    s.stageForAddition(file, branchCommitBlobs.get(file));
                }
                /* files which modified in both current commit and branch commit */
            } else if (!eq(file, splitPointBlobs, branchCommitBlobs)) {
                /* files which modified in different ways */
                if (!eq(file, currentCommitBlobs, branchCommitBlobs)) {
                    String conflictContentsId = writeConflict(file,
                            currentCommitBlobs, branchCommitBlobs);
                    s.stageForAddition(file, conflictContentsId);
                    conflict = true;
                }
            }
        }
        /* files not in split point but in current commit */
        for (String file : currentCommitBlobs.keySet()) {
            /* files in branch commit */
            if (!splitPointBlobs.containsKey(file) && branchCommitBlobs.containsKey(file)) {
                if (!eq(file, currentCommitBlobs, branchCommitBlobs)) {
                    String conflictContentsId = writeConflict(file,
                            currentCommitBlobs, branchCommitBlobs);
                    s.stageForAddition(file, conflictContentsId);
                    conflict = true;
                }
            }
        }
        /* files neither in split point nor in current commit but in branch commit */
        for (String file : branchCommitBlobs.keySet()) {
            if (!splitPointBlobs.containsKey(file) && !currentCommitBlobs.containsKey(file)) {
                checkout(branchCommitId, file);
                s.stageForAddition(file, branchCommitBlobs.get(file));
            }
        }
        /*write in staging area*/
        Utils.writeObject(STAGING, s);
        /* commit */
        commit("Merged " + branchName + " into " + currentBranch + ".", branchCommitId);
        /* if conflict */
        if (conflict) {
            System.out.println("Encountered a merge conflict.");
        }
    }

    /** Merge Helper --- preconditions */
    private static void checkMergePreconditions(String branchName) {
        StagingArea s = Utils.readObject(STAGING, StagingArea.class);
        if (!s.isEmpty()) { /* if staging area is empty, exit */
            System.out.println("You have uncommitted changes.");
            System.exit(0);
        }
        String currentBranch = Utils.readContentsAsString(HEAD);
        if (currentBranch.equals(branchName)) { /* if giving branch equals current branch, exit */
            System.out.println("Cannot merge a branch with itself.");
            System.exit(0);
        }
        /* get current commit, branch commit and their blobs */
        Commit currentCommit = getHeadCommit();
        String branchCommitId = Utils.readContentsAsString(Utils.join(BRANCHES, branchName));
        Commit branchCommit = getCommitById(branchCommitId);
        TreeMap<String, String> currentCommitBlobs = currentCommit.getBlobs();
        TreeMap<String, String> branchCommitBlobs = branchCommit.getBlobs();
        for (String file : getCwdFiles()) { /* If a working file is untracked in the current branch
        and would be overwritten by the merge, exit */
            if (!currentCommitBlobs.containsKey(file) && branchCommitBlobs.containsKey(file)) {
                System.out.println("There is an untracked file in the way; "
                        + "delete it, or add and commit it first.");
                System.exit(0);
            }
        }
        /* get split point and its blobs and id */
        Commit splitPoint = getSplitPoint(branchName);
        String splitPointId = "WhirlPool";
        if (splitPoint != null) {
            splitPointId =  splitPoint.getId();
        }
        if (splitPointId.equals(branchCommitId)) { /* if split point equals branch commit, exit */
            System.out.println("Given branch is an ancestor of the current branch.");
            System.exit(0);
        }
        if (splitPointId.equals(currentCommit.getId())) { /* if split point equals current commit */
            checkoutBranch(branchName);
            System.out.println("Current branch fast-forwarded.");
            System.exit(0);
        }
    }

    /** Merge Helper --- write conflict */
    private static String writeConflict(String fileName, TreeMap<String, String> c,
                                        TreeMap<String, String> g) {
        byte[] header = "<<<<<<< HEAD\n".getBytes(StandardCharsets.UTF_8);
        byte[] mid    = "=======\n".getBytes(StandardCharsets.UTF_8);
        byte[] tail   = ">>>>>>>\n".getBytes(StandardCharsets.UTF_8);
        byte[] currentContents = getContentsByBlobId(c.get(fileName));
        byte[] givingContents = getContentsByBlobId(g.get(fileName));

        byte[] merge = concat(header, currentContents, mid, givingContents, tail);
        String blobsId = Utils.sha1(merge);

        /* override contents */
        File source = new File(fileName);
        Utils.writeContents(source, merge);

        /* change directory BLOBS */
        Utils.writeContents(Utils.join(BLOBS, blobsId), merge);

        return blobsId;
    }

    /** Merger Helper --- concatenate byte[] */
    private static byte[] concat(byte[]... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] p : parts) {
            if (p != null) {
                out.writeBytes(p);
            }
        }
        return out.toByteArray();
    }

    /** Merge Helper --- check file whether equal in different commit */
    private static boolean eq(String file, TreeMap<String, String> c,
                              TreeMap<String, String> g) {
        if (c.get(file) == null) {
            return g.get(file) == null;
        }
        return c.get(file).equals(g.get(file));
    }

    /** Merge Helper --- get split point */
    private static Commit getSplitPoint(String branchName) {
        /* get current commit id */
        String currentCommitId = getHeadCommit().getId();

        /* commits in current branch */
        TreeSet<String> commits = new TreeSet<>();
        while (currentCommitId != null) {
            commits.add(currentCommitId);
            Commit currentCommit = getCommitById(currentCommitId);
            currentCommitId = currentCommit.getParent();
        }
        currentCommitId = getHeadCommit().getId();
        while (currentCommitId != null) {
            commits.add(currentCommitId);
            Commit currentCommit = getCommitById(currentCommitId);
            currentCommitId = currentCommit.getSecondParent();
        }

        /* get branchName commit id */
        String branchCommitId = Utils.readContentsAsString(Utils.join(BRANCHES, branchName));

        while (branchCommitId != null) {
            Commit branchCommit = getCommitById(branchCommitId);
            if (commits.contains(branchCommitId)) {
                return branchCommit;
            }
            branchCommitId = branchCommit.getParent();
        }
        return null;
    }
}
