package com.genwyse.tools;

import java.io.Serializable;

public class Parameter {
  private String commandLineName;
  private String propertyName;
  private String defaultValue;
  private boolean isMandatory;
  private String helpText;
  private boolean listInHelp;
  private Class<Object> dataClass;
  
  public Parameter(String prop_name, boolean is_mandatory, String default_value, String help_text) {
    this (prop_name, is_mandatory, default_value, help_text, true);
  }
  
  public Parameter(String prop_name, boolean is_mandatory, String default_value, String help_text, boolean list_in_help) {
    commandLineName = "-" + prop_name;
    propertyName = prop_name;
    defaultValue = default_value;
    isMandatory = is_mandatory;
    helpText = help_text;
    listInHelp = list_in_help;
  }
  
  public boolean isListInHelp() {
    return listInHelp;
  }

  public boolean isMandatory ()
  {
    return isMandatory;
  }
  
  public String getDefault ()
  {
    return defaultValue;
  }
  
  public Object getHelpText ()
  {
    return helpText;
  }
  
  public String getPropertyName ()
  {
    return propertyName;
  }
  
  public String getCommandLineName ()
  {
    return commandLineName;
  }
  
  public boolean checkValue (Object value)
  {
    return true;
  }
}
