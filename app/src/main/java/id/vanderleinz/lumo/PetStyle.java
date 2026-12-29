package id.vanderleinz.lumo;

enum PetStyle {
    CLASSIC("classic", "Andi", R.drawable.andi_body_klasik, 22f, 68f, 0xfffff6d6, 0xff9ed3ff),
    MOMO("momo", "Momo", R.drawable.andi_body_momo, 17f, 61f, 0xff180e23, 0xffffee90),
    PIKO("piko", "Piko", R.drawable.andi_body_piko, 17f, 63f, 0xff08143e, 0xff1248fc),
    LUMI("lumi", "Lumi", R.drawable.andi_body_lumi, 12f, 56f, 0xff361055, 0xffaf69ff);

    final String id;
    final String label;
    final int body;
    final float eyeSpacing;
    final float eyeY;
    final int faceColor;
    final int sky;

    PetStyle(String id, String label, int body, float eyeSpacing, float eyeY, int faceColor, int sky) {
        this.id = id;
        this.label = label;
        this.body = body;
        this.eyeSpacing = eyeSpacing;
        this.eyeY = eyeY;
        this.faceColor = faceColor;
        this.sky = sky;
    }

    static PetStyle fromId(String id) {
        for (PetStyle style : values()) {
            if (style.id.equals(id)) return style;
        }
        return CLASSIC;
    }
}
