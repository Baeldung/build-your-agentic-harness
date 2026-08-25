///usr/bin/env jbang "$0" "$@" ; exit $?
//JAVA 25

import java.io.File;
import java.nio.file.*;

class Preflight {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("usage: preflight <expected-branch>");
            System.exit(2);
        }
        String branch = capture("git", "rev-parse", "--abbrev-ref", "HEAD").trim();
        if (!branch.equals(args[0])) {
            fail("on branch " + branch + ", expected " + args[0]);
        }
        if (!capture("git", "status", "--porcelain").isBlank()) {
            fail("working tree is not clean");
        }
        if (!onPath("mvn")) {
            fail("mvn not found on PATH");
        }
        System.out.println("OK: preflight clean");
    }

    static void fail(String reason) {
        System.err.println("FAIL: " + reason);
        System.exit(1);
    }

    static String capture(String... command) throws Exception {
        Process p = new ProcessBuilder(command).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes());
        p.waitFor();
        return out;
    }

    static boolean onPath(String tool) {
        String path = System.getenv("PATH");
        String[] exts = System.getProperty("os.name").toLowerCase().contains("win")
            ? new String[] { ".cmd", ".bat", ".exe", "" }
            : new String[] { "" };
        for (String dir : path.split(File.pathSeparator)) {
            for (String ext : exts) {
                if (Files.isRegularFile(Path.of(dir, tool + ext))) {
                    return true;
                }
            }
        }
        return false;
    }
}
