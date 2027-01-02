package com.newmaa.othtech.common.machine.mint;

/** Entry point for the offline mint and three-machine regression suite. */
public final class MintCheck {

    private MintCheck() {}

    public static void main(String[] args) throws Exception {
        MintStructureCheck.run();
        MintAssetsCheck.run();
        MintDieCheck.run();
        MintMathCheck.run();
        MintBatchCheck.run();
        MintTrioCheck.run();
    }
}
