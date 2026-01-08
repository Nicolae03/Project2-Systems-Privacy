package pt.unl.fct.pds.project2.utils;

import pt.unl.fct.pds.project2.model.Node;
import pt.unl.fct.pds.project2.model.Circuit;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CircuitSelector {

    private final Random rng = new Random();

    public Node[] buildVanillaCircuit(Node[] allNodes) {

        if (allNodes == null || allNodes.length == 0) {
            System.err.println("No nodes available to build a circuit.");
            return new Node[0];
        }

        // EXIT
        List<Node> exitCandidates = getExitCandidates(allNodes);
        Node exit = weightedByBandwidth(exitCandidates);

        // GUARD
        List<Node> guardCandidates = getGuardCandidates(allNodes);
        guardCandidates.removeIf(n -> sameFingerprint(n, exit));
        Node guard = weightedByBandwidth(guardCandidates);

        // MIDDLE
        List<Node> middleCandidates = getMiddleCandidates(allNodes, guard, exit);
        Node middle = weightedByBandwidth(middleCandidates);

        return new Node[]{guard, middle, exit};
    }

    public Node[] buildGeographicCircuit(Node[] allNodes, double alpha, double beta) {

        if (allNodes == null || allNodes.length == 0) {
            System.err.println("No nodes available to build geo circuit.");
            return new Node[0];
        }

        List<Node> exitCandidates = getExitCandidates(allNodes);
        Node exit = weightedByBandwidth(exitCandidates);

        List<Node> guardCandidates = getGuardCandidates(allNodes);
        guardCandidates.removeIf(n -> sameFingerprint(n, exit));
        Node guard = weightedByBandwidthWithAlpha(guardCandidates, exit, alpha);

        List<Node> middleCandidates = getMiddleCandidates(allNodes, guard, exit);
        Node middle = weightedByBandwidthWithBeta(middleCandidates, guard, exit, beta);

        return new Node[]{guard, middle, exit};
    }

    private Node weightedByBandwidth(List<Node> nodes) {
        long total = 0;

        for (Node n : nodes) {
            if (n.getBandwidth() > 0) {
                total += n.getBandwidth();
            }
        }

        if (total <= 0) {
            return nodes.get(rng.nextInt(nodes.size()));
        }

        long r = (long) (rng.nextDouble() * total);
        long acc = 0;

        for (Node n : nodes) {
            if (n.getBandwidth() > 0) {
                acc += n.getBandwidth();
                if (acc >= r) return n;
            }
        }

        return nodes.get(nodes.size() - 1);
    }

    private Node weightedByBandwidthWithAlpha(List<Node> guards, Node exit, double alpha) {
        List<Double> weights = new ArrayList<>();
        double total = 0;

        for (Node g : guards) {
            double w = g.getBandwidth();

            if (!g.getCountry().equalsIgnoreCase(exit.getCountry())) {
                w *= (1 + alpha);
            }

            weights.add(w);
            total += w;
        }

        if (total == 0) {
            return guards.get(rng.nextInt(guards.size()));
        }

        double r = rng.nextDouble() * total;
        double acc = 0;

        for (int i = 0; i < guards.size(); i++) {
            acc += weights.get(i);
            if (acc >= r) return guards.get(i);
        }

        return guards.get(guards.size() - 1);
    }

    private Node weightedByBandwidthWithBeta(List<Node> nodes, Node guard, Node exit, double beta) {

        List<Double> weights = new ArrayList<>();
        double total = 0;

        for (Node m : nodes) {

            double w = m.getBandwidth();

            boolean eqGuard = m.getCountry().equalsIgnoreCase(guard.getCountry());
            boolean eqExit = m.getCountry().equalsIgnoreCase(exit.getCountry());

            int c;
            if (!eqGuard && !eqExit) c = 3;
            else if (eqGuard ^ eqExit) c = 2;
            else c = 1;

            w *= (1 + beta * c);

            weights.add(w);
            total += w;
        }

        if (total == 0) {
            return nodes.get(rng.nextInt(nodes.size()));
        }

        double r = rng.nextDouble() * total;
        double acc = 0;

        for (int i = 0; i < nodes.size(); i++) {
            acc += weights.get(i);
            if (acc >= r) return nodes.get(i);
        }

        return nodes.get(nodes.size() - 1);
    }

    private List<Node> getExitCandidates(Node[] all) {
        List<Node> res = new ArrayList<>();
        for (Node n : all) {
            if (hasFlag(n, "Exit") && hasFlag(n, "Running") && hasFlag(n, "Valid")) {
                res.add(n);
            }
        }
        return res;
    }

    private List<Node> getGuardCandidates(Node[] all) {
        List<Node> res = new ArrayList<>();
        for (Node n : all) {
            if (hasFlag(n, "Guard") && hasFlag(n, "Fast")
                    && hasFlag(n, "Running") && hasFlag(n, "Valid")) {
                res.add(n);
            }
        }
        return res;
    }

    private List<Node> getMiddleCandidates(Node[] all, Node guard, Node exit) {
        List<Node> res = new ArrayList<>();
        for (Node n : all) {
            if (sameFingerprint(n, guard) || sameFingerprint(n, exit)) continue;
            if (hasFlag(n, "Fast") && hasFlag(n, "Running") && hasFlag(n, "Valid")) {
                res.add(n);
            }
        }
        return res;
    }

    private boolean hasFlag(Node n, String flag) {
        if (n.getFlags() == null) return false;
        for (String f : n.getFlags()) {
            if (f.equalsIgnoreCase(flag)) return true;
        }
        return false;
    }

    private boolean sameFingerprint(Node a, Node b) {
        if (a == null || b == null) return false;
        if (a.getFingerprint() == null || b.getFingerprint() == null) return false;
        return a.getFingerprint().equals(b.getFingerprint());
    }
}
