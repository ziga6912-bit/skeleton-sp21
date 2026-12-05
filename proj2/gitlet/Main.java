package gitlet;

/** Driver class for Gitlet, a subset of the Git version-control system.
 *  @author sh Gan
 */
public class Main {

    /** Usage: java gitlet.Main ARGS, where ARGS contains
     *  <COMMAND> <OPERAND1> <OPERAND2> ... 
     */
    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Please enter a command.");
            System.exit(0);
        }
        String firstArg = args[0];
        switch(firstArg) {
            case "init":
                if (args.length == 1) {
                    Repository.initialize();
                } else {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                }
                break;
            case "add":
                if (args.length != 2) {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                } else {
                    Repository.add(args[1]);
                }
                break;
            case "commit":
                if (args.length != 2) {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                } else {
                    Repository.commit(args[1], null);
                }
                break;
            case "rm":
                if (args.length != 2) {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                } else {
                    Repository.remove(args[1]);
                }
                break;
            case "log":
                if (args.length == 1) {
                    Repository.log();
                } else {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                }
                break;
            case "global-log":
                if (args.length == 1) {
                    Repository.globalLog();
                } else {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                }
                break;
            case "find":
                if (args.length == 2) {
                    Repository.find(args[1]);
                } else {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                }
                break;
            case "status":
                if (args.length == 1) {
                    Repository.status();
                } else {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                }
                break;
            case "checkout":
                if (args.length == 4) {
                    if (!args[2].equals("--")) {
                        System.out.println("Incorrect operands.");
                        System.exit(0);
                    }
                    Repository.checkout(args[1], args[3]);
                } else if (args.length == 3) {
                    if (!args[1].equals("--")) {
                        System.out.println("Incorrect operands.");
                        System.exit(0);
                    }
                    Repository.checkout(args[2]);
                } else if (args.length == 2) {
                    Repository.checkoutBranch(args[1]);
                } else {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                }
                break;
            case "branch":
                if (args.length != 2) {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                } else {
                    Repository.branch(args[1]);
                }
                break;
            case "rm-branch":
                if (args.length != 2) {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                } else {
                    Repository.rmBranch(args[1]);
                }
                break;
            case "reset":
                if (args.length != 2) {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                } else {
                    Repository.reset(args[1]);
                }
                break;
            case "merge":
                if (args.length != 2) {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                } else {
                    Repository.merge(args[1]);
                }
                break;
        }
    }
}
