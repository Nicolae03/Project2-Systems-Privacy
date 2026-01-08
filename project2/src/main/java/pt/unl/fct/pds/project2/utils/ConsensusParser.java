package pt.unl.fct.pds.project2.utils;

import pt.unl.fct.pds.project2.model.Node;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

public class ConsensusParser {

    private String filename;

    public ConsensusParser() {}
    public ConsensusParser(String filename) { this.filename = filename; }

    public String getFilename() { return filename; }
    public void setFilename(String filename) { this.filename = filename; }

    public Node[] parseConsensus() {

        if (filename == null) {
            System.err.println("ConsensusParser: filename is null!");
            return new Node[0];
        }

        ArrayList<Node> nodes = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {

            String line;
            Node current = null;

            while ((line = br.readLine()) != null) {

                if (line.startsWith("r ")) {

                    String[] p = line.trim().split("\\s+");
                    if (p.length < 9) continue;

                    String nickname = p[1];
                    String fingerprint = p[2];
                    String date = p[4];
                    String time = p[5];
                    String ip = p[6];

                    int orPort = safeInt(p[7]);
                    int dirPort = safeInt(p[8]);

                    LocalDateTime published;
                    try {
                        published = LocalDateTime.parse(date + " " + time, formatter);
                    } catch (Exception e) {
                        published = null;
                    }

                    String country = GeoIPResolver.resolveCountry(ip);

                    current = new Node(
                            nickname,
                            fingerprint,
                            published,
                            ip,
                            orPort,
                            dirPort,
                            new String[0],  
                            "",              
                            0,               
                            country,       
                            ""               
                    );

                    nodes.add(current);
                }

                else if (line.startsWith("s ") && current != null) {
                    String[] flags = line.substring(2).trim().split("\\s+");
                    current.setFlags(flags);
                }

                else if (line.startsWith("w ") && current != null) {

                    String[] parts = line.trim().split("\\s+");
                    for (String part : parts) {
                        if (part.startsWith("Bandwidth=")) {
                            try {
                                int bw = Integer.parseInt(part.split("=")[1]);
                                current.setBandwidth(bw);
                            } catch (Exception ignored) {}
                        }
                    }
                }

                else if (line.startsWith("p ") && current != null) {
                    current.setExitPolicy(line.substring(2).trim());
                }

                else if (line.startsWith("a ") && current != null) {
                }
            }

        } catch (IOException e) {
            System.err.println("Error reading consensus: " + e.getMessage());
        }

        return nodes.toArray(new Node[0]);
    }

    private int safeInt(String s) {
        try { return Integer.parseInt(s); }
        catch (Exception e) { return 0; }
    }
}
