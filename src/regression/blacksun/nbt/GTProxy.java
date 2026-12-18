package gregtech.common;

public final class GTProxy {
    public int tooltipFinisherStyle = 1;

    public enum SeparatorStyle {
        Empty, Dashes, ContinuousLine
    }

    public SeparatorStyle getSeparatorStyle() {
        return SeparatorStyle.Empty;
    }
}
