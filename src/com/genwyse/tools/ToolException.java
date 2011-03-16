package com.genwyse.tools;

public class ToolException extends Exception {
  private static final long serialVersionUID = -1372550329861165211L;
  public ToolException () { super (); }
  public ToolException (String message) { super (message); }
  public ToolException (String message, Throwable cause) { super (message, cause); }
  public ToolException (Throwable cause) { super (cause); }
}
