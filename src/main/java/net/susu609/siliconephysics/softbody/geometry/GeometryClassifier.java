package net.susu609.siliconephysics.softbody.geometry;

import java.util.*;
/** Conservative classification. Semantic overlays require explicit binding. */
public final class GeometryClassifier {
    public enum Kind { SOLID, FLAT, DUPLICATE }
    public Map<String,Kind> classify(ModelGeometry g) {
        Map<String,Kind> result=new LinkedHashMap<>();
        Set<List<Object>> seen=new HashSet<>();
        for(var c:g.cubes()) {
            if(result.containsKey(c.id())) throw new IllegalArgumentException("duplicate cube ID");
            result.put(c.id(),c.volume()<1e-12?Kind.FLAT:
                seen.add(List.of(c.part(),c.min(),c.max(),c.pivot(),c.rotationXDegrees(),Optional.ofNullable(c.wedge())))?Kind.SOLID:Kind.DUPLICATE);
        }
        return Map.copyOf(result);
    }
}
