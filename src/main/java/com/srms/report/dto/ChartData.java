package com.srms.report.dto;

import java.util.List;

/** Labels and values for one chart. Serialised to JSON strings that templates put in data-* attributes. */
public record ChartData(List<String> labels, List<? extends Number> values) {

    public boolean isEmpty() {
        return values.stream().allMatch(v -> v.doubleValue() == 0);
    }

    public String labelsJson() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < labels.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('"');
            for (char c : labels.get(i).toCharArray()) {
                switch (c) {
                    case '"' -> sb.append("\\\"");
                    case '\\' -> sb.append("\\\\");
                    case '<' -> sb.append("\\u003c");
                    case '>' -> sb.append("\\u003e");
                    case '&' -> sb.append("\\u0026");
                    default -> sb.append(c < 0x20 ? ' ' : c);
                }
            }
            sb.append('"');
        }
        return sb.append(']').toString();
    }

    public String valuesJson() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(values.get(i) instanceof java.math.BigDecimal bd ? bd.toPlainString() : String.valueOf(values.get(i)));
        }
        return sb.append(']').toString();
    }
}
