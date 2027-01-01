package dev.oneweather.trial;

import java.util.regex.Pattern;

/* loaded from: classes.dex */
final class Reading {
    String condition;
    String degrees;
    int rank;
    int skies;
    boolean skyConflict;
    boolean tempConflict;
    int temps;
    static final Pattern temp = Pattern.compile("[-−+]?[0-9]{1,3} *° *[CF]?");
    static final String atom = "(?:(?:mostly|partly|heavy|light|moderate|scattered|isolated|freezing|patchy|blowing|dense|few|very|occasional|passing|small|large) ){0,2}(?:clear|sunny|cloudy|overcast|fair|hazy|haze|mist|fog|foggy|breezy|windy|wind|smoke|dust|dust storm|sandstorm|rain|drizzle|showers?|rain showers?|snow|snow showers?|tornado|ice pellets?|flurries|sleet|ice|hail|blizzard|wintry mix|rain and snow|rain/snow|thunderstorms?|storms?|t-storms?|severe thunderstorms?|tornadoes)";
    static final Pattern sky = Pattern.compile("(?i)" + atom + "(?:(?: and | with (?:a )?|/| / | & )" + atom + "){0,2}");
    int bestTemp = -1;
    int bestSky = -1;

    Reading() {
    }

    static boolean old(long j, long j2) {
        return j2 <= 0 || j < j2 || j - j2 >= 1800000;
    }

    void accept(String str, int i) {
        String trim = str.trim().replaceAll("[ \\t]+", " ");
        if (temp.matcher(trim).matches()) {
            this.temps++;
            String replace = trim.replace(" ", "").replace((char) 8722, '-');
            if (this.rank <= this.bestTemp) {
                if (this.rank == this.bestTemp && !replace.equals(this.degrees)) {
                    if (replace.endsWith("°") && this.degrees.startsWith(replace)) {
                        return;
                    }
                    if (!this.degrees.endsWith("°") || !replace.startsWith(this.degrees)) {
                        this.tempConflict = true;
                        return;
                    } else {
                        this.degrees = replace;
                        return;
                    }
                }
                return;
            }
            this.bestTemp = this.rank;
            this.degrees = replace;
            this.tempConflict = false;
            return;
        }
        if (sky.matcher(trim).matches()) {
            this.skies++;
            if (this.rank <= this.bestSky) {
                if (this.rank != this.bestSky || this.condition.equalsIgnoreCase(trim)) {
                    return;
                }
                this.skyConflict = true;
                return;
            }
            this.bestSky = this.rank;
            this.condition = trim;
            this.skyConflict = false;
        }
    }

    boolean hasSky() {
        return (this.skyConflict || this.condition == null) ? false : true;
    }

    boolean ready() {
        return (!hasSky() || this.degrees == null || this.tempConflict) ? false : true;
    }

    String reason() {
        return this.skyConflict ? "Multiple conditions" : this.tempConflict ? hasSky() ? "Condition only · Multiple temperatures" : "Multiple temperatures only" : ready() ? "Matched" : hasSky() ? "Condition only" : this.degrees != null ? "Temperature only" : "No match";
    }

    void label(String str, int i, boolean z) {
        label(str, i, z, 0, true);
    }

    void label(String str, int i, boolean z, int i2, boolean z2) {
        boolean z3 = i2 == 0 || ((float) i) < ((float) i2) * 0.29f;
        this.rank = (z3 ? 4 : 0) + (z2 ? 2 : 0) + (z ? 8 : 0);
        if (z3 || z) {
            String trim = str.replace((char) 8722, '-').replace((char) 160, ' ').replaceAll("[\\p{Cf}]", "").trim().replaceAll("[ \\t]+"," ");
            if (z && trim.matches("[-+]?[0-9]{1,3}")) {
                trim = String.valueOf(trim) + "°";
            }
            if (temp.matcher(trim).matches() || sky.matcher(trim).matches()) {
                accept(trim, i);
                return;
            }
            if (!z2) {
                this.rank--;
            }
            if (this.rank < 0) {
                this.rank = 0;
            }
            String[] split = trim.split("[,;\n|]");
            for (String str2 : split) {
                String replaceFirst = str2.trim().replaceFirst("(?i)^(?:current (?:weather|temperature|conditions?)|weather|temperature)[: ]+", "").replaceFirst("(?i) *degrees?(?: (?:fahrenheit|celsius))?$", "°");
                if (!replaceFirst.matches("(?i).*(?:feels like|high |low |forecast|tomorrow).*")) {
                    if (temp.matcher(replaceFirst).matches() || sky.matcher(replaceFirst).matches()) {
                        accept(replaceFirst, i);
                    } else {
                        int indexOf = replaceFirst.indexOf(176);
                        if (indexOf >= 0) {
                            int i3 = indexOf + 1;
                            String trim2 = replaceFirst.substring(0, i3).trim();
                            String trim3 = replaceFirst.substring(i3).trim();
                            if (temp.matcher(trim2).matches() && sky.matcher(trim3).matches()) {
                                accept(trim2, i);
                                accept(trim3, i);
                            }
                        }
                    }
                }
            }
        }
    }
}
