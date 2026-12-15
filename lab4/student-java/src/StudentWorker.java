import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

final class StudentWorker {
    static int partition(String category, int partitions) {
        return Math.floorMod(category.hashCode(), partitions);
    }

    static void map(Broker.Chunk chunk, int partitions, int level, Broker broker) throws Exception {
        Map<String, Long> combined = new HashMap<>();
        for (String row : chunk.rows()) {
            Order order = parseOrder(row, broker);
            if (order == null || !order.status().equals("PAID")) {
                continue;
            }
            String category = order.category();
            if (level >= 2) {
                combined.merge(category, order.value(), Long::sum);
            } else {
                broker.append(partition(category, partitions), order.orderId(), category, order.value());
            }
        }
        for (Map.Entry<String, Long> e : combined.entrySet()) {
            if (e.getValue() > 0) {
                String category = e.getKey();
                broker.append(partition(category, partitions), chunk.id() + ":" + category, category, e.getValue());
            }
        }
        broker.ack(chunk.tag());
    }

    static void reduce(int partition, int level, Broker broker) throws Exception {
        Map<String, Long> sums = new HashMap<>();
        Set<String> seen = new HashSet<>();

        int offset = broker.offset(partition);
        Broker.Batch batch = broker.read(partition, offset, 64);
        while (batch.state() != Broker.State.EOF) {
            if (batch.state() == Broker.State.WAIT) {
                Thread.sleep(5);
            } else {
                for (Broker.Record record : batch.records()) {
                    if (seen.add(record.key())) {
                        sums.merge(record.category(), record.value(), Long::sum);
                    }
                    offset = record.offset() + 1;
                }
                broker.commit(partition, offset);
            }
            batch = broker.read(partition, offset, 64);
        }
        for (Map.Entry<String, Long> e : sums.entrySet()) {
            if (e.getValue() > 0) {
                broker.result(partition, e.getKey(), e.getValue());
            }
        }
    }

    private static Order parseOrder(String row, Broker broker) throws Exception {
        String[] fields = row.split(",", -1);
        if (fields.length != 4) {
            broker.dlq(row);
            return null;
        }
        String orderId = fields[0];
        String category = fields[1];
        String valueStr = fields[2];
        String status = fields[3];
        if (orderId.isBlank() || category.isBlank() || !valueStr.matches("[0-9]+")) {
            broker.dlq(row);
            return null;
        }
        long value;
        try {
            value = Long.parseLong(valueStr);
        } catch (NumberFormatException e) {
            broker.dlq(row);
            return null;
        }

        if (!status.equals("PAID") && !status.equals("CANCELLED") && !status.equals("PENDING")) {
            broker.dlq(row);
            return null;
        }
        return new Order(orderId, category, value, status);
    }

    private record Order(String orderId, String category, long value, String status) {
    }
}
