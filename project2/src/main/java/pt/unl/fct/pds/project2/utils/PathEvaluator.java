package pt.unl.fct.pds.project2.utils;

import pt.unl.fct.pds.project2.model.Circuit;
import pt.unl.fct.pds.project2.model.Node;

import java.io.PrintWriter;
import java.util.*;


public class PathEvaluator {

    private final Node[] nodes;
    private final Random rnd;

    private final List<Node> fastNodes = new ArrayList<>();
    private final List<Node> guardNodes = new ArrayList<>();
    private final List<Node> nonZeroBwNodes = new ArrayList<>();

    public PathEvaluator(Node[] nodes) {
        this(nodes, System.currentTimeMillis());
    }

    public PathEvaluator(Node[] nodes, long seed) {
        this.nodes = nodes;
        this.rnd = new Random(seed);
        precomputeLists();
    }

    private void precomputeLists() {
        for (Node n : nodes) {
            if (n.getBandwidth() > 0) {
                nonZeroBwNodes.add(n);
                if (hasFlag(n, "Fast")) {
                    fastNodes.add(n);
                }
                if (hasFlag(n, "Guard")) {
                    guardNodes.add(n);
                }
            }
        }
    }

    public void runSingleDemo(double alpha, double beta) {
        Circuit vanilla = buildVanillaCircuit();
        Circuit geo = buildGeoAwareCircuit(alpha, beta);

        Node[] v = vanilla.getNodes();
        Node[] g = geo.getNodes();

        System.out.println();
        System.out.println("--- Vanilla Circuit ---");
        printNode("Guard ", v[0]);
        printNode("Middle", v[1]);
        printNode("Exit  ", v[2]);

        System.out.println();
        System.out.println("--- Geography-Aware Circuit ---");
        printNode("Guard ", g[0]);
        printNode("Middle", g[1]);
        printNode("Exit  ", g[2]);
    }

    private void printNode(String role, Node n) {
        System.out.printf(
                "%s: %s (%s) BW=%d%n",
                role,
                n.getNickname(),
                n.getCountry(),
                n.getBandwidth()
        );
    }

    public void runExperiments(int m, double alpha, double beta) {

        if (m <= 0) {
            System.out.println("m must be > 0");
            return;
        }

        Map<Node, Integer> freqVGlobal = new HashMap<>();
        Map<Node, Integer> freqVGuard = new HashMap<>();
        Map<Node, Integer> freqVMiddle = new HashMap<>();
        Map<Node, Integer> freqVExit = new HashMap<>();

        Map<Node, Integer> freqGGlobal = new HashMap<>();
        Map<Node, Integer> freqGGuard = new HashMap<>();
        Map<Node, Integer> freqGMiddle = new HashMap<>();
        Map<Node, Integer> freqGExit = new HashMap<>();

        int[] bwVanilla = new int[m];
        int[] bwGeo = new int[m];

        for (int i = 0; i < m; i++) {
            Circuit cV = buildVanillaCircuit();
            Node[] v = cV.getNodes();
            Node vg = v[0], vm = v[1], ve = v[2];

            inc(freqVGlobal, vg);
            inc(freqVGlobal, vm);
            inc(freqVGlobal, ve);

            inc(freqVGuard, vg);
            inc(freqVMiddle, vm);
            inc(freqVExit, ve);

            bwVanilla[i] = circuitBandwidth(v);

            Circuit cG = buildGeoAwareCircuit(alpha, beta);
            Node[] g = cG.getNodes();
            Node gg = g[0], gm = g[1], ge = g[2];

            inc(freqGGlobal, gg);
            inc(freqGGlobal, gm);
            inc(freqGGlobal, ge);

            inc(freqGGuard, gg);
            inc(freqGMiddle, gm);
            inc(freqGExit, ge);

            bwGeo[i] = circuitBandwidth(g);
        }

        int totalGlobal = 3 * m;

        double hVGlobal = entropy(freqVGlobal, totalGlobal);
        double hVGuard = entropy(freqVGuard, m);
        double hVMiddle = entropy(freqVMiddle, m);
        double hVExit = entropy(freqVExit, m);

        double hGGlobal = entropy(freqGGlobal, totalGlobal);
        double hGGuard = entropy(freqGGuard, m);
        double hGMiddle = entropy(freqGMiddle, m);
        double hGExit = entropy(freqGExit, m);

        long sumV = 0, sumG = 0;
        int minV = Integer.MAX_VALUE, maxV = 0;
        int minG = Integer.MAX_VALUE, maxG = 0;

        for (int i = 0; i < m; i++) {
            int bv = bwVanilla[i];
            int bg = bwGeo[i];

            sumV += bv;
            sumG += bg;

            if (bv < minV) minV = bv;
            if (bv > maxV) maxV = bv;

            if (bg < minG) minG = bg;
            if (bg > maxG) maxG = bg;
        }

        double avgV = (double) sumV / m;
        double avgG = (double) sumG / m;

        System.out.println();
        System.out.println("=== Evaluation over " + m + " circuits ===");

        System.out.println("\n-- Node diversity (unique nodes used) --");
        System.out.println("Vanilla  Global: " + freqVGlobal.size());
        System.out.println("Vanilla  Guard : " + freqVGuard.size());
        System.out.println("Vanilla  Middle: " + freqVMiddle.size());
        System.out.println("Vanilla  Exit  : " + freqVExit.size());

        System.out.println("Geo-Aware Global: " + freqGGlobal.size());
        System.out.println("Geo-Aware Guard : " + freqGGuard.size());
        System.out.println("Geo-Aware Middle: " + freqGMiddle.size());
        System.out.println("Geo-Aware Exit  : " + freqGExit.size());

        System.out.println("\n-- Shannon Entropy --");
        System.out.printf("Vanilla  Global: %.4f%n", hVGlobal);
        System.out.printf("Vanilla  Guard : %.4f%n", hVGuard);
        System.out.printf("Vanilla  Middle: %.4f%n", hVMiddle);
        System.out.printf("Vanilla  Exit  : %.4f%n", hVExit);

        System.out.printf("Geo-Aware Global: %.4f%n", hGGlobal);
        System.out.printf("Geo-Aware Guard : %.4f%n", hGGuard);
        System.out.printf("Geo-Aware Middle: %.4f%n", hGMiddle);
        System.out.printf("Geo-Aware Exit  : %.4f%n", hGExit);

        System.out.println("\n-- Circuit bandwidth (min over 3 hops) --");
        System.out.printf("Vanilla  avg: %.2f   min: %d   max: %d%n", avgV, minV, maxV);
        System.out.printf("Geo-Aware avg: %.2f   min: %d   max: %d%n", avgG, minG, maxG);

        writeBandwidthCSV(bwVanilla, bwGeo);
    }

    private void writeBandwidthCSV(int[] bwVanilla, int[] bwGeo) {
        try (PrintWriter pw = new PrintWriter("results_bandwidth.csv")) {
            pw.println("circuit,vanilla_bw,geo_bw");
            for (int i = 0; i < bwVanilla.length; i++) {
                pw.printf("%d,%d,%d%n", i + 1, bwVanilla[i], bwGeo[i]);
            }
            System.out.println("\nresults_bandwidth.csv written (para gráficos no Excel, etc.)");
        } catch (Exception e) {
            System.err.println("Error writing results_bandwidth.csv: " + e.getMessage());
        }
    }


    public Circuit buildVanillaCircuit() {
        Node exit = selectExitVanilla();
        Node guard = selectGuardVanilla(exit);
        Node middle = selectMiddleVanilla(guard, exit);

        Node[] path = new Node[]{guard, middle, exit};
        int bw = circuitBandwidth(path);

        return new Circuit(0, path, bw);
    }

    public Circuit buildGeoAwareCircuit(double alpha, double beta) {
        Node exit = selectExitVanilla();                 
        Node guard = selectGuardGeo(exit, alpha);        
        Node middle = selectMiddleGeo(guard, exit, beta);

        Node[] path = new Node[]{guard, middle, exit};
        int bw = circuitBandwidth(path);

        return new Circuit(0, path, bw);
    }

    private int circuitBandwidth(Node[] path) {
        int min = Integer.MAX_VALUE;
        for (Node n : path) {
            if (n.getBandwidth() < min) {
                min = n.getBandwidth();
            }
        }
        return (min == Integer.MAX_VALUE ? 0 : min);
    }


    private Node selectExitVanilla() {
        List<Node> candidates = new ArrayList<>();

        if (!fastNodes.isEmpty()) {
            candidates.addAll(fastNodes);
        } else if (!nonZeroBwNodes.isEmpty()) {
            candidates.addAll(nonZeroBwNodes);
        } else {
            return randomAnyNode();
        }

        double[] weights = new double[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            weights[i] = candidates.get(i).getBandwidth();
        }

        return weightedRandom(candidates, weights);
    }

    private Node selectGuardVanilla(Node exit) {
        List<Node> candidates = new ArrayList<>();

        for (Node n : guardNodes) {
            if (n == exit) continue;
            if (sameSubnet16(n, exit)) continue;
            candidates.add(n);
        }

        if (candidates.isEmpty()) {
            candidates.addAll(guardNodes.isEmpty() ? nonZeroBwNodes : guardNodes);
        }

        if (candidates.isEmpty()) {
            return randomAnyNode();
        }

        double[] weights = new double[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            weights[i] = candidates.get(i).getBandwidth();
        }

        return weightedRandom(candidates, weights);
    }

    private Node selectMiddleVanilla(Node guard, Node exit) {
        List<Node> candidates = new ArrayList<>();

        for (Node n : fastNodes) {
            if (n == guard || n == exit) continue;
            if (sameSubnet16(n, guard)) continue;
            if (sameSubnet16(n, exit)) continue;
            candidates.add(n);
        }

        if (candidates.isEmpty()) {
            candidates.addAll(fastNodes.isEmpty() ? nonZeroBwNodes : fastNodes);
        }

        if (candidates.isEmpty()) {
            return randomAnyNode();
        }

        double[] weights = new double[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            weights[i] = candidates.get(i).getBandwidth();
        }

        return weightedRandom(candidates, weights);
    }


    private Node selectGuardGeo(Node exit, double alpha) {
        List<Node> candidates = new ArrayList<>();

        for (Node n : guardNodes) {
            if (n == exit) continue;
            if (sameSubnet16(n, exit)) continue;
            candidates.add(n);
        }

        if (candidates.isEmpty()) {
            candidates.addAll(guardNodes.isEmpty() ? nonZeroBwNodes : guardNodes);
        }

        if (candidates.isEmpty()) {
            return randomAnyNode();
        }

        double[] weights = new double[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            Node n = candidates.get(i);
            double w = n.getBandwidth();

            if (!safeEquals(n.getCountry(), exit.getCountry())) {
                w = w * (1.0 + alpha);
            }
            weights[i] = w;
        }

        return weightedRandom(candidates, weights);
    }

    private Node selectMiddleGeo(Node guard, Node exit, double beta) {
        List<Node> candidates = new ArrayList<>();

        for (Node n : fastNodes) {
            if (n == guard || n == exit) continue;
            if (sameSubnet16(n, guard)) continue;
            if (sameSubnet16(n, exit)) continue;
            candidates.add(n);
        }

        if (candidates.isEmpty()) {
            candidates.addAll(fastNodes.isEmpty() ? nonZeroBwNodes : fastNodes);
        }

        if (candidates.isEmpty()) {
            return randomAnyNode();
        }

        double[] weights = new double[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            Node n = candidates.get(i);
            double w = n.getBandwidth();

            int same = 0;
            if (safeEquals(n.getCountry(), guard.getCountry())) same++;
            if (safeEquals(n.getCountry(), exit.getCountry())) same++;

            int c;
            if (same == 2) c = 1;      
            else if (same == 1) c = 2; 
            else c = 3;                

            w = w * (1.0 + (beta * c));
            weights[i] = w;
        }

        return weightedRandom(candidates, weights);
    }


    private boolean hasFlag(Node n, String flag) {
        String[] flags = n.getFlags();
        if (flags == null) return false;
        for (String f : flags) {
            if (f.equalsIgnoreCase(flag)) return true;
        }
        return false;
    }

    private boolean sameSubnet16(Node a, Node b) {
        String sa = subnet16(a);
        String sb = subnet16(b);
        return !sa.isEmpty() && sa.equals(sb);
    }

    private String subnet16(Node n) {
        String ip = n.getIpAddress();
        if (ip == null || ip.contains(":")) return "";
        String[] parts = ip.split("\\.");
        if (parts.length < 2) return "";
        return parts[0] + "." + parts[1];
    }

    private Node weightedRandom(List<Node> candidates, double[] weights) {
        double total = 0.0;
        for (double w : weights) total += w;

        if (total <= 0) {
            return candidates.get(rnd.nextInt(candidates.size()));
        }

        double r = rnd.nextDouble() * total;
        double acc = 0.0;

        for (int i = 0; i < candidates.size(); i++) {
            acc += weights[i];
            if (r <= acc) {
                return candidates.get(i);
            }
        }
        return candidates.get(candidates.size() - 1);
    }

    private Node randomAnyNode() {
        if (nodes.length == 0) return null;
        return nodes[rnd.nextInt(nodes.length)];
    }

    private void inc(Map<Node, Integer> map, Node n) {
        map.put(n, map.getOrDefault(n, 0) + 1);
    }

    private double entropy(Map<Node, Integer> freq, int total) {
        if (total == 0) return 0.0;
        double h = 0.0;
        for (int count : freq.values()) {
            double p = (double) count / total;
            if (p > 0) {
                h += -p * (Math.log(p) / Math.log(2.0));
            }
        }
        return h;
    }

    private boolean safeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return a.equalsIgnoreCase(b);
    }
}
