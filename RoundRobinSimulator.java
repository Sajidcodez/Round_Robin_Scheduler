import java.io.BufferedReader;
import java.io.FileReader;
import java.util.*;

/**
 * Round Robin (preemptive) CPU Scheduling Simulator.
 *
 * Default behavior:
 *  - Generates 100 processes using the assignment's arrival/runtime/deadline cycles.
 *  - Uses time quantum = 1 unless overridden.
 *
 * Optional CSV behavior:
 *  - java RoundRobinSimulator myprocesses.csv
 *  - CSV format: pid,arrival,runtime,deadline
 *
 * Optional quantum override:
 *  - java RoundRobinSimulator 2
 *  - java RoundRobinSimulator myprocesses.csv 3
 *
 * Output:
 *  - Prints completion time for each process.
 */
public class RoundRobinSimulator {

    static class Process {
        int pid;
        int arrival;
        int runtime;
        int remaining;
        int deadline; // absolute deadline (not used by RR but stored)

        Process(int pid, int arrival, int runtime, int deadline) {
            this.pid = pid;
            this.arrival = arrival;
            this.runtime = runtime;
            this.remaining = runtime;
            this.deadline = deadline;
        }
    }

    public static void main(String[] args) throws Exception {
        List<Process> processes;
        int quantum = 1;

        if (args.length == 0) {
            processes = generateDefaultProcesses(100);
        } else if (args.length == 1) {
            if (isInteger(args[0])) {
                quantum = Integer.parseInt(args[0]);
                processes = generateDefaultProcesses(100);
            } else {
                processes = loadFromCsv(args[0]);
            }
        } else {
            // args.length == 2
            processes = isInteger(args[0]) ? generateDefaultProcesses(100) : loadFromCsv(args[0]);
            quantum = isInteger(args[0]) ? Integer.parseInt(args[0]) : Integer.parseInt(args[1]);
        }

        if (quantum <= 0) {
            throw new IllegalArgumentException("Time quantum must be >= 1");
        }

        Map<Integer, Integer> completionTimes = simulateRoundRobin(processes, quantum);

        // Print completion times ordered by PID
        List<Integer> pids = new ArrayList<>(completionTimes.keySet());
        Collections.sort(pids);
        for (int pid : pids) {
            System.out.println("Process " + pid + " completed at time " + completionTimes.get(pid));
        }
    }

    static boolean isInteger(String s) {
        try { Integer.parseInt(s); return true; }
        catch (Exception e) { return false; }
    }

    /**
     * Generates the required default 100-process workload:
     * - Processes 0-9 arrive at time 0
     * - Process 10 arrives at time 5, then every 5 time units thereafter
     * - Runtime cycle: 5,10,15,...,50 repeating every 10
     * - Relative deadline cycle: 10,20,30,...,100 repeating every 10
     * - Absolute deadline = arrival + relativeDeadline
     */
    static List<Process> generateDefaultProcesses(int n) {
        List<Process> list = new ArrayList<>();
        for (int pid = 0; pid < n; pid++) {
            int arrival = (pid < 10) ? 0 : (pid - 9) * 5;
            int runtime = ((pid % 10) + 1) * 5;          // 5..50 repeating
            int relDeadline = ((pid % 10) + 1) * 10;     // 10..100 repeating
            int deadline = arrival + relDeadline;        // absolute deadline
            list.add(new Process(pid, arrival, runtime, deadline));
        }
        return list;
    }

    /**
     * Loads processes from a CSV file: pid,arrival,runtime,deadline
     */
    static List<Process> loadFromCsv(String path) throws Exception {
        List<Process> list = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                String[] parts = line.split(",");
                int pid = Integer.parseInt(parts[0].trim());
                int arrival = Integer.parseInt(parts[1].trim());
                int runtime = Integer.parseInt(parts[2].trim());
                int deadline = Integer.parseInt(parts[3].trim());

                list.add(new Process(pid, arrival, runtime, deadline));
            }
        }
        return list;
    }

    /**
     * Simulates Round Robin scheduling (preemptive) with discrete time steps.
     *
     * Rule:
     *  - Ready queue is FIFO.
     *  - Run front process for up to quantum time units.
     *  - If unfinished, enqueue to back.
     *  - Add arrivals as time advances (including during a quantum).
     */
    static Map<Integer, Integer> simulateRoundRobin(List<Process> processes, int quantum) {
        processes.sort(Comparator.comparingInt((Process p) -> p.arrival).thenComparingInt(p -> p.pid));

        Map<Integer, Integer> completion = new HashMap<>();
        ArrayDeque<Process> ready = new ArrayDeque<>();

        int n = processes.size();
        int index = 0;

        // start time at first arrival
        int time = processes.get(0).arrival;

        while (completion.size() < n) {
            // add all arrivals up to current time
            while (index < n && processes.get(index).arrival <= time) {
                ready.addLast(processes.get(index));
                index++;
            }

            if (ready.isEmpty()) {
                // CPU idle: jump to next arrival if any
                if (index < n) {
                    time = processes.get(index).arrival;
                    continue;
                } else {
                    break;
                }
            }

            Process current = ready.removeFirst();
            int runFor = Math.min(quantum, current.remaining);

            // simulate tick-by-tick so arrivals during the quantum are handled correctly
            for (int i = 0; i < runFor; i++) {
                current.remaining--;
                time++;

                while (index < n && processes.get(index).arrival <= time) {
                    ready.addLast(processes.get(index));
                    index++;
                }

                if (current.remaining == 0) {
                    completion.put(current.pid, time);
                    break;
                }
            }

            if (!completion.containsKey(current.pid)) {
                ready.addLast(current);
            }
        }

        return completion;
    }
}
