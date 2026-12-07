package algorithms;

import interfaces.DiskScheduler;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import models.DiskResult;

public class DiskCLOOK implements DiskScheduler {

    @Override
    public DiskResult schedule(int initialHead, int diskSize, List<Integer> requests, String direction) {
        List<Integer> sequence = new ArrayList<>();
        List<Integer> steps = new ArrayList<>();

        List<Integer> lower = new ArrayList<>();   // requests serviced after the jump (RIGHT) or first (LEFT)
        List<Integer> upper = new ArrayList<>();   // requests serviced first (RIGHT) or after the jump (LEFT)
        boolean goRight = "RIGHT".equalsIgnoreCase(direction);

        for (int req : requests) {
            if (goRight) {
                if (req >= initialHead) upper.add(req); else lower.add(req);
            } else {
                if (req <= initialHead) lower.add(req); else upper.add(req);
            }
        }

        List<Integer> order = new ArrayList<>();
        if (goRight) {
            // Sweep right (ascending), jump to the smallest request, continue ascending
            Collections.sort(upper);
            Collections.sort(lower);
            order.addAll(upper);
            order.addAll(lower);
        } else {
            // Sweep left (descending), jump to the largest request, continue descending
            lower.sort(Collections.reverseOrder());
            upper.sort(Collections.reverseOrder());
            order.addAll(lower);
            order.addAll(upper);
        }

        sequence.add(initialHead);
        int current = initialHead;
        int total = 0;

        for (int target : order) {
            int dist = Math.abs(target - current);
            steps.add(dist);
            total += dist;
            sequence.add(target);
            current = target;
        }

        double avg = requests.isEmpty() ? 0.0 : (double) total / requests.size();
        return new DiskResult(sequence, steps, total, avg);
    }
}