///usr/bin/env jbang "$0" "$@" ; exit $?
//JAVA 25

import java.nio.file.*;
import java.util.List;

class CommitScope {
    static final String[] ALLOWED = { "src/main/", "src/test/" };

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("usage: commit-scope <changed-paths.txt>");
            System.exit(2);
        }
        List<String> paths = Files.readAllLines(Path.of(args[0]));
        for (String path : paths) {
            if (path.isBlank()) {
                continue;
            }
            boolean allowed = false;
            for (String prefix : ALLOWED) {
                if (path.startsWith(prefix)) {
                    allowed = true;
                    break;
                }
            }
            if (!allowed) {
                System.err.println("FAIL: out-of-scope path: " + path);
                System.exit(1);
            }
        }
        System.out.println("OK: commit scope clean");
    }
}
