package com.thi.ncpdp.config;

import java.util.List;

public class RecordTypeDefinition {
    private String name;
    private String description;
    private List<FieldDefinition> fields;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<FieldDefinition> getFields() { return fields; }
    public void setFields(List<FieldDefinition> fields) { this.fields = fields; }
}
