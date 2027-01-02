package com.newmaa.othtech.recipe.hyperology;

import gregtech.api.enums.Element;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;

/**
 * Stable construction keys in atomic number order. Each row gives the GT identity, representative A, atomic
 * mass in u and construction tier. Ordinary elements use the most abundant isotope or a representative nuclide
 * where no abundance is tabulated. Explicit NH isotope names take precedence (including U-238 and Pu-239).
 * Offline data: IAEA LiveChart ground_states, abundance and atomic_mass (micro-u), AME2020.
 * https://www-nds.iaea.org/relnsd/v1/data?fields=ground_states&nuclides=all
 */
public enum HyperologyElement {

    H(Element.H, 1, 1.0078250319, 9),
    D(Element.D, 2, 2.01410177784, 10),
    T(Element.T, 3, 3.01604928132, 11),
    He(Element.He, 4, 4.00260325413, 9),
    He_3(Element.He_3, 3, 3.01602932197, 10),
    Li(Element.Li, 7, 7.01600343426, 9),
    Li_7(Element.Li, 7, 7.01600343426, 10, "Lithium7"),
    Be(Element.Be, 9, 9.012183062, 10),
    B(Element.B, 11, 11.009305166, 9),
    C(Element.C, 12, 12.0, 9),
    N(Element.N, 14, 14.00307400425, 9),
    O(Element.O, 16, 15.99491461926, 9),
    F(Element.F, 19, 18.99840316207, 9),
    Ne(Element.Ne, 20, 19.99244017525, 10),
    Na(Element.Na, 23, 22.98976928195, 9),
    Mg(Element.Mg, 24, 23.985041689, 9),
    Al(Element.Al, 27, 26.981538408, 9),
    Si(Element.Si, 28, 27.97692653442, 9),
    P(Element.P, 31, 30.97376199768, 9),
    S(Element.S, 32, 31.97207117354, 9),
    Cl(Element.Cl, 35, 34.968852694, 9),
    Ar(Element.Ar, 40, 39.96238312204, 9),
    K(Element.K, 39, 38.96370648482, 9),
    Ca(Element.Ca, 40, 39.96259085, 9),
    Sc(Element.Sc, 45, 44.955907051, 10),
    Ti(Element.Ti, 48, 47.947940677, 10),
    V(Element.V, 51, 50.943957664, 10),
    Cr(Element.Cr, 52, 51.940504714, 9),
    Mn(Element.Mn, 55, 54.93804304, 9),
    Fe(Element.Fe, 56, 55.934935537, 9),
    Co(Element.Co, 59, 58.933193524, 9),
    Ni(Element.Ni, 58, 57.93534165, 9),
    Cu(Element.Cu, 63, 62.929597119, 9),
    Zn(Element.Zn, 64, 63.929141776, 9),
    Ga(Element.Ga, 69, 68.925573528, 10),
    Ge(Element.Ge, 74, 73.92117776, 10),
    As(Element.As, 75, 74.921594562, 9),
    Se(Element.Se, 80, 79.916521761, 10),
    Br(Element.Br, 79, 78.918337574, 10),
    Kr(Element.Kr, 84, 83.91149772708, 10),
    Rb(Element.Rb, 85, 84.91178973604, 10),
    Sr(Element.Sr, 88, 87.905612253, 10),
    Y(Element.Y, 89, 88.905838156, 10),
    Zr(Element.Zr, 90, 89.904698755, 10),
    Nb(Element.Nb, 93, 92.90637317, 9),
    Mo(Element.Mo, 98, 97.905403609, 10),
    Tc(Element.Tc, 98, 97.907211206, 12),
    Ru(Element.Ru, 102, 101.904340312, 11),
    Rh(Element.Rh, 103, 102.905494081, 11),
    Pd(Element.Pd, 106, 105.903480287, 11),
    Ag(Element.Ag, 107, 106.905091509, 10),
    Cd(Element.Cd, 114, 113.903364998, 10),
    In(Element.In, 115, 114.903878772, 10),
    Sn(Element.Sn, 120, 119.902202557, 9),
    Sb(Element.Sb, 121, 120.903811353, 9),
    Te(Element.Te, 130, 129.906222745, 10),
    I(Element.I, 127, 126.904472592, 10),
    Xe(Element.Xe, 132, 131.90415508346, 10),
    Cs(Element.Cs, 133, 132.905451958, 10),
    Ba(Element.Ba, 138, 137.905247059, 10),
    La(Element.La, 139, 138.906362927, 10),
    Ce(Element.Ce, 140, 139.905448433, 10),
    Pr(Element.Pr, 141, 140.907659604, 10),
    Nd(Element.Nd, 142, 141.907728824, 10),
    Pm(Element.Pm, 145, 144.912755748, 12),
    Sm(Element.Sm, 152, 151.919738646, 11),
    Eu(Element.Eu, 153, 152.921236789, 12),
    Gd(Element.Gd, 158, 157.9241112, 10),
    Tb(Element.Tb, 159, 158.925353707, 11),
    Dy(Element.Dy, 164, 163.929180819, 11),
    Ho(Element.Ho, 165, 164.930329116, 11),
    Er(Element.Er, 166, 165.930301067, 11),
    Tm(Element.Tm, 169, 168.934218956, 11),
    Yb(Element.Yb, 174, 173.938867545, 11),
    Lu(Element.Lu, 175, 174.940777211, 11),
    Hf(Element.Hf, 180, 179.946559537, 11),
    Ta(Element.Ta, 181, 180.947998528, 10),
    W(Element.W, 184, 183.95093318, 10),
    Re(Element.Re, 187, 186.955752217, 12),
    Os(Element.Os, 192, 191.961478765, 11),
    Ir(Element.Ir, 193, 192.962923753, 11),
    Pt(Element.Pt, 195, 194.964794325, 11),
    Au(Element.Au, 197, 196.966570103, 10),
    Hg(Element.Hg, 202, 201.970643604, 10),
    Tl(Element.Tl, 205, 204.974427318, 10),
    Pb(Element.Pb, 208, 207.976652005, 9),
    Bi(Element.Bi, 209, 208.980398599, 10),
    Po(Element.Po, 209, 208.982430361, 12),
    At(Element.At, 210, 209.987147423, 12),
    Rn(Element.Rn, 222, 222.017576017, 11),
    Fr(Element.Fr, 223, 223.019734241, 12),
    Ra(Element.Ra, 226, 226.025408186, 12),
    Ra_226(Element.Ra, 226, 226.025408186, 12, "Radium226"),
    Ac(Element.Ac, 227, 227.027750594, 12),
    Th(Element.Th, 232, 232.038053606, 11),
    Th_232(Element.Th, 232, 232.038053606, 11, "Thorium232"),
    Th_234(Element.Th, 234, 234.043599801, 12, "Thorium234"),
    Pa(Element.Pa, 231, 231.0358825, 12),
    Pa_233(Element.Pa, 233, 233.040246535, 12, "Protactinium233"),
    U(Element.U, 238, 238.050786936, 11),
    U_232(Element.U, 232, 232.037154765, 12, "Uranium232"),
    U_233(Element.U, 233, 233.039634294, 12, "Uranium233"),
    U_235(Element.U_235, 235, 235.043928117, 11),
    Np(Element.Np, 237, 237.04817164, 12),
    Np_238(Element.Np, 238, 238.050944603, 12, "Neptunium238"),
    Np_239(Element.Np, 239, 239.052937538, 12, "Neptunium239"),
    Pu(Element.Pu, 239, 239.052161596, 12),
    Pu_238(Element.Pu, 238, 238.049558175, 12, "Plutonium238"),
    Pu_241(Element.Pu_241, 241, 241.056849651, 12),
    Am(Element.Am, 243, 243.061379889, 12),
    Cm(Element.Cm, 247, 247.070352678, 12),
    Bk(Element.Bk, 247, 247.070305889, 12),
    Cf(Element.Cf, 251, 251.079587171, 12),
    Es(Element.Es, 252, 252.082979173, 13),
    Fm(Element.Fm, 257, 257.095105419, 13),
    Md(Element.Md, 258, 258.098433634, 13),
    No(Element.No, 259, 259.100998364, 13),
    Lr(Element.Lr, 266, 266.119874, 13),
    Rf(Element.Rf, 267, 267.121787, 13),
    Db(Element.Db, 268, 268.125669, 13),
    Sg(Element.Sg, 269, 269.128495, 13),
    Bh(Element.Bh, 270, 270.133366, 13),
    Hs(Element.Hs, 277, 277.151772, 13),
    Mt(Element.Mt, 278, 278.156487, 13),
    Ds(Element.Ds, 281, 281.164545, 13),
    Rg(Element.Rg, 282, 282.169343, 13),
    Cn(Element.Cn, 285, 285.177227, 13),
    Nh(Element.Nh, 286, 286.182456, 13),
    Fl(Element.Fl, 289, 289.190517, 13),
    Mc(Element.Mc, 290, 290.196235, 13),
    Lv(Element.Lv, 293, 293.204583, 13),
    Ts(Element.Ts, 294, 294.21084, 13),
    Og(Element.Og, 294, 294.213979, 13);

    public static final int SPLIT_TICKS = 20;
    private static final double EU_PER_U = 931.49410372e6 * 96485.3321233 * 5.1 / 30074.72;
    private final Element element;
    public final int tier, protons, neutrons;
    private final double mass;
    private final String dustName;

    HyperologyElement(Element element, int a, double mass, int tier) {
        this(element, a, mass, tier, null);
    }

    HyperologyElement(Element element, int a, double mass, int tier, String dustName) {
        this.element = element;
        this.protons = Math.toIntExact(element.getProtons());
        this.neutrons = a - protons;
        this.mass = mass;
        this.tier = tier;
        this.dustName = dustName;
    }

    public int splitPower() {
        // Neutral atomic mass includes the electrons. Apply a UHV handling floor for H and D.
        double defect = protons * (1.0072764665789 + 0.0005485799090441) + neutrons * 1.00866491606 - mass;
        return Math.toIntExact(Math.max(GTValues.VP[9], (long) Math.ceil(defect * EU_PER_U / SPLIT_TICKS)));
    }

    public String materialName() {
        if (dustName != null) return dustName;
        return switch (element) {
            case La -> "Lanthanum";
            case W -> "Tungsten";
            case Fl, Fr -> element.mName + "_GT5U";
            case He_3 -> "Helium_3";
            case Ts -> "Tennessine";
            default -> element.mName.replace("-", "");
        };
    }

    public boolean matches(Materials material) {
        return dustName == null && material.mElement == element;
    }
}
