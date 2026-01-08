package pt.unl.fct.pds;

import pt.unl.fct.pds.project2.model.Node;
import pt.unl.fct.pds.project2.utils.ConsensusParser;
import pt.unl.fct.pds.project2.utils.PathEvaluator;


public class Project2 {

    public static void main(String[] args) {

        System.out.println("Welcome to the Circuit Simulator!");

        ConsensusParser parser = new ConsensusParser("consensus");
        Node[] nodes = parser.parseConsensus();

        System.out.println("Total nodes parsed: " + nodes.length);
        if (nodes.length == 0) {
            System.err.println("No nodes parsed. Exiting.");
            return;
        }

        PathEvaluator evaluator = new PathEvaluator(nodes);

        double alpha = 0.7;  
        double beta  = 0.3;  

        evaluator.runSingleDemo(alpha, beta);

        int m = 5000; 
        evaluator.runExperiments(m, alpha, beta);
    }
}
