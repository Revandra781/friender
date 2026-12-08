package friender.model;

import friender.data.ArrayUtil;
import friender.data.Text;
import friender.exception.DataFileException;

public class University {
    private final String id;
    private final String name;
    private final String shortName;
    private final String state;
    private final String city;
    private final double lat;
    private final double lng;
    private String[] domains; // student email domains only; staff domains never pass

    public University(String id, String name, String shortName, String state, String city, double lat, double lng, String[] domains) {
        this.id = id;
        this.name = name;
        this.shortName = shortName;
        this.state = state;
        this.city = city;
        this.lat = lat;
        this.lng = lng;
        this.domains = domains;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getShortName() { return shortName; }
    public String getState() { return state; }
    public String getCity() { return city; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }
    public String[] getDomains() { return domains; }

    /** Exact match only: staff.x.edu.my must not pass for x.edu.my. */
    public boolean hasDomain(String domain) {
        return ArrayUtil.contains(domains, domain);
    }

    public void addDomain(String domain) {
        if (!hasDomain(domain)) domains = ArrayUtil.append(domains, domain);
    }

    public String toLine() {
        return String.join("|", id, Text.escape(name), Text.escape(shortName), Text.escape(state), Text.escape(city),
                Double.toString(lat), Double.toString(lng), Text.joinList(domains));
    }

    public static University fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 8) throw new DataFileException("universities.txt", lineNo, "expected 8 fields, found " + f.length);
        try {
            return new University(f[0], Text.unescape(f[1]), Text.unescape(f[2]), Text.unescape(f[3]), Text.unescape(f[4]),
                    Double.parseDouble(f[5]), Double.parseDouble(f[6]), Text.splitList(f[7]));
        } catch (NumberFormatException e) {
            throw new DataFileException("universities.txt", lineNo, "bad coordinate");
        }
    }
}
