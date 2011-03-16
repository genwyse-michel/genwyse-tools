package com.genwyse.tools;

import java.util.Enumeration;
import java.util.Hashtable;

public class Parameters extends Hashtable<String,Parameter> {
  /**
   * 
   */
  private static final long serialVersionUID = 3113971142915265449L;

  public Parameters(Parameter[] parameters) {
    append(parameters);
  }
  
  public Parameters(Parameters inherited_parameters, Parameter[] parameters) {
    append (inherited_parameters);
    append (parameters);
  }

  public Parameters(Parameters inherited_parameters) {
    append (inherited_parameters);
  }

  public void append (Parameter[] parameters) {
    for (int i=0; i<parameters.length; i++) {
      Parameter p = parameters[i];
      this.put(p.getPropertyName(), p);
    }    
  }
  public void append (Parameters parameters) {
    Enumeration<Parameter> e = parameters.elements();
    while (e.hasMoreElements()) {
      Parameter p = e.nextElement();
      this.put(p.getPropertyName(), p);
    }
  }
  
  public Parameter findOption (String s)
  {
    Enumeration<Parameter> e = elements();
    while (e.hasMoreElements()) {
      Parameter p = e.nextElement();
      if (p.getCommandLineName().equals(s)) {
        return p;
      }
    }
    return null;
  }
  
  public Parameter findProperty (String s)
  {
    Enumeration<Parameter> e = elements();
    while (e.hasMoreElements()) {
      Parameter p = e.nextElement();
      if (p.getPropertyName().equals(s)) {
        return p;
      }
    }
    return null;
  }
}
