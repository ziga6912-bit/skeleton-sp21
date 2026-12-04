package gitlet;

import java.io.Serializable;
import java.util.TreeMap;
import java.util.TreeSet;

public class StagingArea implements Serializable {

    /** maps from blobs' name to their id */
    private TreeMap<String, String> additions;
    private TreeSet<String> removals;

    public StagingArea() {
        additions = new TreeMap<>();
        removals = new TreeSet<>();
    }

    /** clear staging area */
    public void clear() {
        additions.clear();
        removals.clear();
    }

    /** check whether staging area is empty */
    public boolean isEmpty() {
        return additions.isEmpty() && removals.isEmpty();
    }

    /** get stagingAdditionArea */
    public TreeMap<String, String> getAdditions() {
        return additions;
    }

    /** get stagingRemovalArea */
    public TreeSet<String> getRemovals() {
        return removals;
    }

    /** check whether a file is in stagingAdditionArea */
    public boolean isStagedForAddition(String fileName) {
        return additions.containsKey(fileName);
    }

    /** check whether a file is in stagingRemovalArea */
    public boolean isStagedForRemoval(String fileName) {
        return removals.contains(fileName);
    }

    /** add a file into stagingAdditionArea */
    public void stageForAddition(String fileName, String id) {
        additions.put(fileName, id);
    }

    /** add a file into stagingRemovalArea */
    public void stageForRemoval(String fileName) {
        removals.add(fileName);
    }

    /** remove a file from stagingAdditionArea*/
    public void unstageAddition(String fileName) {
        additions.remove(fileName);
    }

    /** remove a file from stagingRemovalArea*/
    public void unstageRemoval(String fileName) {
        removals.remove(fileName);
    }
}
