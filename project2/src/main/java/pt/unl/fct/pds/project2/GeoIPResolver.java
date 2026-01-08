package pt.unl.fct.pds.project2.utils;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;


public class GeoIPResolver {

    private static final List<Entry> entries = new ArrayList<>();
    private static boolean loaded = false;

    public static class Entry {
        long start;
        long end;
        String country;

        Entry(long s, long e, String c) {
            start = s;
            end = e;
            country = c;
        }
    }


    private static void loadDB() {
        if (loaded) return;

        try {
            InputStream is = GeoIPResolver.class.getClassLoader()
                    .getResourceAsStream("geoip.csv");

            if (is == null) {
                System.err.println("⚠ geoip.csv NOT FOUND in resources!");
                loaded = true;
                return;
            }

            BufferedReader br = new BufferedReader(new InputStreamReader(is));
            String line;

            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");

                if (parts.length < 3) continue;

                long start = Long.parseLong(parts[0].replace("\"", ""));
                long end = Long.parseLong(parts[1].replace("\"", ""));
                String country = parts[2].replace("\"", "").trim().toUpperCase();

                entries.add(new Entry(start, end, country));
            }

            loaded = true;
            System.out.println("GeoIP database loaded: " + entries.size() + " ranges");

        } catch (Exception e) {
            System.err.println("Error loading geoip.csv: " + e.getMessage());
        }
    }


    private static long ipToLong(String ip) {
        try {
            byte[] addr = InetAddress.getByName(ip).getAddress();
            long val = 0;
            for (byte b : addr) {
                val = (val << 8) | (b & 0xFF);
            }
            return val;
        } catch (Exception e) {
            return -1;
        }
    }


    public static String resolveCountry(String ip) {
        loadDB();

        long target = ipToLong(ip);
        if (target < 0) return "UNKNOWN";

        for (Entry e : entries) {
            if (target >= e.start && target <= e.end)
                return e.country;
        }

        return "UNKNOWN";
    }
}
