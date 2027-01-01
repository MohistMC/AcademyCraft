package com.mohistmc.academy.client.effect;

/**
 * 1.12.2 ArcPatterns + EntitySurroundArc 内置模板集。
 */
public final class ArcPatterns {

    public static final int GEN = 20;

    public enum Pattern {
        WEAK, CHARGING, THIN_CONTINUOUS, STRONG, AOE
    }

    public enum SurroundType {
        THIN(4), NORMAL(6), BOLD(5);

        public final int count;

        SurroundType(int count) {
            this.count = count;
        }
    }

    private static ArcFactory.Arc[] weakArc;
    private static ArcFactory.Arc[] chargingArc;
    private static ArcFactory.Arc[] thinContiniousArc;
    private static ArcFactory.Arc[] strongArc;
    private static ArcFactory.Arc[] aoeArc;

    private static ArcFactory.Arc[] thinTemplates;
    private static ArcFactory.Arc[] normalTemplates;
    private static ArcFactory.Arc[] boldTemplates;

    private ArcPatterns() {
    }

    public static ArcFactory.Arc[] get(Pattern pattern) {
        return switch (pattern) {
            case WEAK -> {
                if (weakArc == null) {
                    ArcFactory fac = new ArcFactory();
                    fac.branchFactor = 0.15;
                    fac.passes = 6;
                    fac.maxOffset = 1.1;
                    weakArc = fac.generateList(GEN, 20, 20);
                }
                yield weakArc;
            }
            case CHARGING -> {
                if (chargingArc == null) {
                    ArcFactory fac = new ArcFactory();
                    fac.branchFactor = 0.3;
                    fac.passes = 5;
                    fac.width = 0.1;
                    fac.maxOffset = 1.2;
                    chargingArc = fac.generateList(GEN, 20, 20);
                }
                yield chargingArc;
            }
            case THIN_CONTINUOUS -> {
                if (thinContiniousArc == null) {
                    ArcFactory fac = new ArcFactory();
                    fac.branchFactor = 0.2;
                    fac.passes = 5;
                    fac.width = 0.08;
                    fac.maxOffset = 1.2;
                    thinContiniousArc = fac.generateList(GEN, 20, 20);
                }
                yield thinContiniousArc;
            }
            case STRONG -> {
                if (strongArc == null) {
                    ArcFactory fac = new ArcFactory();
                    fac.branchFactor = 0.3;
                    fac.passes = 5;
                    fac.width = 0.3;
                    fac.maxOffset = 1.4;
                    strongArc = fac.generateList(GEN, 20, 20);
                }
                yield strongArc;
            }
            case AOE -> {
                if (aoeArc == null) {
                    ArcFactory fac = new ArcFactory();
                    fac.branchFactor = 0.28;
                    fac.passes = 5;
                    fac.width = 0.13;
                    fac.maxOffset = 1.2;
                    aoeArc = fac.generateList(GEN, 20, 20);
                }
                yield aoeArc;
            }
        };
    }

    public static ArcFactory.Arc[] templates(SurroundType type) {
        return switch (type) {
            case THIN -> {
                if (thinTemplates == null) {
                    ArcFactory factory = new ArcFactory();
                    factory.widthShrink = 0.9;
                    factory.maxOffset = 0.8;
                    factory.passes = 3;
                    factory.width = 0.2;
                    factory.branchFactor = 0.7;
                    thinTemplates = factory.generateList(10, 1.5, 2);
                }
                yield thinTemplates;
            }
            case NORMAL -> {
                if (normalTemplates == null) {
                    ArcFactory factory = new ArcFactory();
                    factory.widthShrink = 0.9;
                    factory.maxOffset = 0.8;
                    factory.passes = 3;
                    factory.width = 0.3;
                    factory.branchFactor = 0.7;
                    normalTemplates = factory.generateList(10, 3, 4);
                }
                yield normalTemplates;
            }
            case BOLD -> {
                if (boldTemplates == null) {
                    ArcFactory factory = new ArcFactory();
                    factory.widthShrink = 0.9;
                    factory.maxOffset = 1.2;
                    factory.passes = 3;
                    factory.width = 0.35;
                    factory.branchFactor = 0.45;
                    boldTemplates = factory.generateList(10, 3.5, 4.5);
                }
                yield boldTemplates;
            }
        };
    }
}
