package com.genwyse.email;

public class EmailException extends Exception {
  /**
   * 
   */
  private static final long serialVersionUID = 1036674432144221353L;


  /**
   * Creates a new instance of EmailException.
   *
   * @param explanation The message associated with the exception
   */
  public EmailException( String explanation )
  {
      super( explanation );
  }


  /**
   * Creates a new instance of EmailException.
   */
  public EmailException( Throwable cause )
  {
      super( cause );
  }


  /**
   * Creates a new instance of EmailException.
   *
   * @param explanation The message associated with the exception
   * @param cause The root cause for this exception
   */
  public EmailException( String explanation, Throwable cause )
  {
      super( explanation, cause );
  }
}
