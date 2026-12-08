package algorithms;

import interfaces.CPUScheduler;
import java.util.ArrayList;
import java.util.List;
import models.CPUProcess;
import models.CPUResult;
import models.GanttBlock;

public class CPUPriorityNonPreemptive implements CPUScheduler {

    @Override
    public CPUResult schedule(List<CPUProcess> inputProcesses, int unusedTimeQuantum) {
        return schedule(inputProcesses, true);
    }

    public CPUResult schedule(List<CPUProcess> inputProcesses, boolean lowerNumberHigherPriority) {
        if (inputProcesses == null || inputProcesses.isEmpty()) {
            throw new IllegalArgumentException("Process list cannot be empty.");
        }

        List<CPUProcess> displayOrder = new ArrayList<>();
        int totalBurstTime = 0;
        for (CPUProcess p : inputProcesses) {
            if (p.getArrivalTime() < 0) {
                throw new IllegalArgumentException("Arrival time cannot be negative for " + p.getPid());
            }
            if (p.getBurstTime() <= 0) {
                throw new IllegalArgumentException("Burst time must be positive for " + p.getPid());
            }
            CPUProcess copy = p.copy();
            displayOrder.add(copy);
            totalBurstTime += copy.getBurstTime();
        }

        int n = displayOrder.size();
        boolean[] completed = new boolean[n];
        List<GanttBlock> ganttBlocks = new ArrayList<>();

        int completedCount = 0;
        int currentTime = 0;
        int totalIdleTime = 0;

        while (completedCount < n) {
            int bestIdx = -1;

            for (int i = 0; i < n; i++) {
                if (completed[i]) continue;
                CPUProcess candidate = displayOrder.get(i);
                if (candidate.getArrivalTime() > currentTime) continue;

                if (bestIdx == -1) {
                    bestIdx = i;
                } else {
                    CPUProcess best = displayOrder.get(bestIdx);
                    boolean higherPriority = lowerNumberHigherPriority
                            ? candidate.getPriority() < best.getPriority()
                            : candidate.getPriority() > best.getPriority();

                    if (higherPriority) {
                        bestIdx = i;
                    } else if (candidate.getPriority() == best.getPriority()) {
                        // Tie-break by earlier arrival time (FCFS), then original input order
                        if (candidate.getArrivalTime() < best.getArrivalTime()) {
                            bestIdx = i;
                        }
                    }
                }
            }

            // If no process has arrived yet, advance clock to the earliest arriving process
            if (bestIdx == -1) {
                int nextArrivalTime = Integer.MAX_VALUE;
                for (int i = 0; i < n; i++) {
                    if (!completed[i]) {
                        nextArrivalTime = Math.min(nextArrivalTime, displayOrder.get(i).getArrivalTime());
                    }
                }
                if (nextArrivalTime > currentTime) {
                    ganttBlocks.add(new GanttBlock("IDLE", currentTime, nextArrivalTime, true));
                    totalIdleTime += (nextArrivalTime - currentTime);
                    currentTime = nextArrivalTime;
                }
                continue;
            }

            CPUProcess chosen = displayOrder.get(bestIdx);
            chosen.setFirstStartTime(currentTime);

            int sliceStart = currentTime;
            int sliceEnd = currentTime + chosen.getBurstTime();
            ganttBlocks.add(new GanttBlock(chosen.getPid(), sliceStart, sliceEnd, false));

            currentTime = sliceEnd;
            chosen.setRemainingTime(0);
            chosen.setCompletionTime(currentTime);
            chosen.setTurnaroundTime(chosen.getCompletionTime() - chosen.getArrivalTime());
            chosen.setWaitingTime(chosen.getTurnaroundTime() - chosen.getBurstTime());
            chosen.setResponseTime(chosen.getFirstStartTime() - chosen.getArrivalTime());

            completed[bestIdx] = true;
            completedCount++;
        }

        double sumWT = 0.0;
        double sumTAT = 0.0;
        double sumRT = 0.0;
        for (CPUProcess p : displayOrder) {
            sumWT += p.getWaitingTime();
            sumTAT += p.getTurnaroundTime();
            sumRT += p.getResponseTime();
        }

        int totalElapsedTime = currentTime;
        double avgWT = sumWT / n;
        double avgTAT = sumTAT / n;
        double avgRT = sumRT / n;
        double cpuUtilization = totalElapsedTime > 0
                ? ((double) totalBurstTime / totalElapsedTime) * 100.0
                : 0.0;
        double throughput = totalElapsedTime > 0
                ? (double) n / totalElapsedTime
                : 0.0;

        return new CPUResult(
                displayOrder,
                ganttBlocks,
                totalElapsedTime,
                totalIdleTime,
                avgWT,
                avgTAT,
                avgRT,
                cpuUtilization,
                throughput
        );
    }
}