package com.genwyse.email;

import javax.mail.MessagingException;

public class EmailServer {
  private boolean withDebug = false;
  private static boolean addSecurityProviderDone = false;
  private java.util.Properties props;
  private javax.mail.Authenticator auth;
  private String userName;
  private String userPass;
  private javax.mail.Session session = null;
  
  public EmailServer (String hostname, String smtp_port) {
    this(hostname, smtp_port, "", "", false);
  }
  
  public EmailServer (String hostname, String smtp_port, String user, String pass, boolean use_ssl) {

    props = new java.util.Properties();
    props.put("mail.smtp.host", hostname);
    props.put("mail.smtp.port", smtp_port);
    props.put("mail.smtp.socketFactory.port", smtp_port);
    auth = null;
    
    if (use_ssl) {
      setSSLAuth();
    }
    
    if (!"".equals(pass)) {
      setAuth(user, pass);
    }
    
  }
  
  public void setDebug (boolean with_debug)
  {
    withDebug = with_debug;
    if (withDebug) {
      props.put("mail.debug", "true");
    }
    else {
      props.put("mail.debug", "false");
    }
  }
  
  public void setSSLAuth()
  {
    if (!addSecurityProviderDone) {
      int res = java.security.Security.addProvider(new com.sun.net.ssl.internal.ssl.Provider());
      System.err.println ("ReportServlet: addProvider com.sun.net.ssl.internal.ssl.Provider = "+res);
      addSecurityProviderDone = true;
    }
    props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
    props.put("mail.smtp.socketFactory.fallback", "false");
    
  }
  
  public void setAuth(String user, String pass)
  {
    userName = user;
    userPass = pass;
    if (!"".equals(userPass)) {
      props.put("mail.smtp.auth", "true");
      auth = new javax.mail.Authenticator() {
        protected javax.mail.PasswordAuthentication getPasswordAuthentication() {
            return new javax.mail.PasswordAuthentication(userName, userPass);
        }
      };
    }
  }
  
  protected javax.mail.Session getSMTPSession()
  {
    if (session==null) {
      session = javax.mail.Session.getInstance(props,auth);
    }

    if (withDebug) {
      session.setDebug(true);
    }
    
    return session; 
  }
  
  // Nouvelle interface
  public Email createEmail (String from)
  {
    return new Email(this, from);
  }

  
  // Ancienne interfacte
  @Deprecated
  public Email createEmail(String from, String to, String subject) throws MessagingException
  {
    Email email = new Email(getSMTPSession(), from, to, subject);
    return email;
  }
  
  @Deprecated
  public Email createEmail(String from, String[] to, String[] cc, String[] bcc, String subject) throws MessagingException
  {
	return new Email(getSMTPSession(), from, to, cc, bcc, subject);
  }
  
}

