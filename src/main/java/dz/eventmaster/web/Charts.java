package dz.eventmaster.web;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Prepares monthly rows for the bar charts: a rounded axis maximum and each bar's height in percent. */
final class Charts {

    private Charts() {
    }

    /**
     * Adds "<field>Percent" (0-100) to every row and returns the axis maximum, a round
     * number (1, 2 or 5 times a power of ten) at or above the largest value.
     */
    static long scale(List<Map<String, Object>> rows, String field) {
        double largest = 0;
        for (Map<String, Object> row : rows) {
            largest = Math.max(largest, value(row.get(field)));
        }
        long axisMax = niceCeiling(largest);
        for (Map<String, Object> row : rows) {
            row.put(field + "Percent", Math.round(value(row.get(field)) * 1000.0 / axisMax) / 10.0);
        }
        return axisMax;
    }

    private static double value(Object number) {
        return number instanceof BigDecimal big ? big.doubleValue() : ((Number) number).doubleValue();
    }

    private static long niceCeiling(double value) {
        if (value <= 4) {
            return 4; // small counts: an axis of 0-2-4 keeps whole-number gridlines
        }
        double power = Math.pow(10, Math.floor(Math.log10(value)));
        for (double step : new double[] {1, 2, 4, 5, 10}) {
            if (value <= step * power) {
                return (long) (step * power);
            }
        }
        return (long) (10 * power);
    }
}
