package net.susu609.siliconephysics.softbody.geometry;

public record ChestSegment(Side side,Role role,ModelGeometry.Cube cube,String parentId) {
    public enum Side { RIGHT, LEFT }
    public enum Role { INNER, OUTER }
}
