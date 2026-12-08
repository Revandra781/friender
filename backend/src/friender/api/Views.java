package friender.api;

import friender.data.Database;
import friender.model.*;
import friender.service.Rules;

import java.time.Instant;

/** Turns model objects into the JSON shapes the frontend's TypeScript types expect. */
public final class Views {
    private Views() {
    }

    static String iso(long millis) {
        return Instant.ofEpochMilli(millis).toString();
    }

    static void university(JsonBuilder j, University u) {
        j.beginObject()
                .field("id", u.getId()).field("name", u.getName()).field("shortName", u.getShortName())
                .field("state", u.getState()).field("city", u.getCity())
                .field("lat", u.getLat()).field("lng", u.getLng())
                .field("domains", u.getDomains())
                .endObject();
    }

    static void interest(JsonBuilder j, Interest i) {
        j.beginObject().field("id", i.getId()).field("en", i.label("en")).field("ms", i.label("ms")).endObject();
    }

    /** Your own full profile. Never sent about anyone else. */
    static void profile(JsonBuilder j, Student s) {
        j.beginObject()
                .field("id", s.getId()).field("universityId", s.getUniversityId())
                .field("nickname", s.getNickname()).field("faculty", s.getFaculty()).field("year", s.getYear())
                .field("lookingFor", s.getLookingFor()).field("prompt", s.getPrompt())
                .field("interests", s.getInterests()).field("palette", s.getPalette())
                .field("unlimitedRange", s.isUnlimitedRange()).field("ownUniOnly", s.isOwnUniOnly())
                .field("allowPhotoReveal", s.isAllowPhotoReveal()).field("hideFaculty", s.isHideFaculty())
                .field("createdAt", iso(s.getCreatedAt())).field("status", s.getStatus())
                .field("idVerified", s.isIdVerified())
                .field("lat", s.getLat()).field("lng", s.getLng())
                .endObject();
    }

    static void me(JsonBuilder j, Student s, Database db) {
        j.beginObject().field("email", s.getEmail()).key("university");
        university(j, db.findUniversity(s.getUniversityId()));
        j.field("idVerified", s.isIdVerified()).key("profile");
        if (s.hasProfile()) profile(j, s);
        else j.value((String) null);
        j.field("isAdmin", s.canModerate()).field("reverifyDue", iso(s.getReverifyDue())).endObject();
    }

    static void card(JsonBuilder j, Card c) {
        Student t = c.target;
        j.beginObject()
                .field("id", t.getId()).field("nickname", t.getNickname())
                .field("uniId", c.uni.getId()).field("uniShort", c.uni.getShortName()).field("uniState", c.uni.getState())
                .field("faculty", t.isHideFaculty() ? null : t.getFaculty()).field("year", t.getYear())
                .field("lookingFor", t.getLookingFor()).field("prompt", t.getPrompt())
                .field("interests", t.getInterests()).field("shared", c.shared)
                .field("palette", t.getPalette()).field("distanceKm", c.distanceKm).field("sameUni", c.sameUni)
                .endObject();
    }

    static void message(JsonBuilder j, Message m) {
        j.beginObject()
                .field("id", m.getId()).field("matchId", m.getMatchId()).field("sender", m.getSender())
                .field("body", m.getBody()).field("createdAt", iso(m.getCreatedAt()))
                .endObject();
    }

    static void matchSummary(JsonBuilder j, Student viewer, Match m, Database db) {
        Student other = db.findStudent(m.other(viewer.getId()));
        Card c = Rules.toCard(viewer, other, Rules.distanceBetween(viewer, other, db), db);
        j.beginObject().field("id", m.getId()).key("other");
        card(j, c);
        j.field("crossUni", !c.sameUni).field("createdAt", iso(m.getCreatedAt())).key("lastMessage");
        Message last = db.lastMessage(m.getId());
        if (last == null) j.value((String) null);
        else message(j, last);
        j.field("revealMine", db.hasConsent(m.getId(), viewer.getId()))
                .field("revealTheirs", db.hasConsent(m.getId(), other.getId()))
                .endObject();
    }

    private static String nameOf(String id, Database db) {
        Student s = db.findStudent(id);
        if (s == null) return "Deleted";
        return s.hasProfile() ? s.getNickname() : s.getEmail();
    }

    static void adminOverview(JsonBuilder j, Database db) {
        j.beginObject().key("reports").beginArray();
        for (int i = db.getReportCount() - 1; i >= 0; i--) {
            Report r = db.getReports()[i];
            j.beginObject()
                    .field("id", r.getId()).field("reporter", r.getReporter()).field("reported", r.getReported())
                    .field("reason", r.getReason()).field("details", r.getDetails())
                    .field("createdAt", iso(r.getCreatedAt())).field("status", r.getStatus())
                    .field("reportedName", nameOf(r.getReported(), db)).field("reporterName", nameOf(r.getReporter(), db))
                    .endObject();
        }
        j.endArray().key("accounts").beginArray();
        // Most-reported first: selection order over a small index array.
        int n = db.getAccountCount();
        int[] order = new int[n];
        int[] counts = new int[n];
        for (int i = 0; i < n; i++) {
            order[i] = i;
            counts[i] = db.countReportsAgainst(db.getAccounts()[i].getId());
        }
        for (int i = 1; i < n; i++) {
            int k = order[i];
            int x = i - 1;
            while (x >= 0 && counts[order[x]] < counts[k]) {
                order[x + 1] = order[x];
                x--;
            }
            order[x + 1] = k;
        }
        for (int i = 0; i < n; i++) {
            Account a = db.getAccounts()[order[i]];
            if (!(a instanceof Student s)) continue;
            University u = db.findUniversity(s.getUniversityId());
            j.beginObject()
                    .field("id", s.getId()).field("nickname", nameOf(s.getId(), db))
                    .field("uniShort", u == null ? "" : u.getShortName()).field("idVerified", s.isIdVerified())
                    .field("status", s.getStatus()).field("reports", counts[order[i]]).field("role", s.role())
                    .endObject();
        }
        j.endArray().key("universities").beginArray();
        for (int i = 0; i < db.getUniversityCount(); i++) university(j, db.getUniversities()[i]);
        j.endArray().key("requests").beginArray();
        for (int i = 0; i < db.getRequestCount(); i++) {
            UniRequest r = db.getRequests()[i];
            if (!"pending".equals(r.getStatus())) continue;
            j.beginObject()
                    .field("id", r.getId()).field("uniName", r.getUniName()).field("domain", r.getDomain())
                    .field("createdAt", iso(r.getCreatedAt())).field("status", r.getStatus())
                    .endObject();
        }
        j.endArray().endObject();
    }
}
