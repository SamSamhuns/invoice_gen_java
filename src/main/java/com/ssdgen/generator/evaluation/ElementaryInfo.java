package com.ssdgen.generator.evaluation;

public class ElementaryInfo {
    private int x;
    private int y;
    private String content;

    public ElementaryInfo() {
    }

    public ElementaryInfo(int x, int y, String content) {
        this.x = x;
        this.y = y;
        this.content = content;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    @Override
    public String toString() {
        return "ElementaryInfo{" +
                "x=" + x +
                ", y=" + y +
                ", content='" + content + '\'' +
                '}';
    }
}
