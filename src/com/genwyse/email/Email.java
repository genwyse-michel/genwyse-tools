package com.genwyse.email;

import java.io.File;
import java.io.IOException;

import javax.mail.MessagingException;
import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;

import org.apache.commons.lang3.StringEscapeUtils;

public class Email {
  private MimeMessage msg;
  private String emailFrom;
  private InternetAddress[] emailToAddresses = null;
  private InternetAddress[] emailCcAdresses = null;
  private InternetAddress[] emailBccAdresses = null;
  private String emailSubject;
  javax.mail.Multipart multipartContent;

  
  public Email (javax.mail.Session session, String from_user, String to_user, String email_subject) throws MessagingException {
    this(session, from_user, new String[]{to_user}, email_subject);
  }
  
  public Email (javax.mail.Session session, String from_user, String[] to_users, String email_subject) throws MessagingException {
    this(session, from_user, to_users, null, null, email_subject);
  }
  
  public Email (javax.mail.Session session, String from_user, String[] to_users, String[] cc_users, String[] bcc_users, String email_subject) throws MessagingException {

    msg = new MimeMessage(session);
    emailFrom = from_user;
    if (to_users!=null) {
      emailToAddresses = makeAddresses(to_users);
    }
    if (cc_users!=null) {
      emailCcAdresses = makeAddresses(cc_users);
    }
    if (bcc_users!=null) {
      emailBccAdresses = makeAddresses(bcc_users);
    }
    emailSubject = email_subject;
    
    msg.setFrom(new InternetAddress(emailFrom));
    
    if (emailToAddresses!=null && emailToAddresses.length>0) {
      msg.setRecipients(javax.mail.Message.RecipientType.TO, emailToAddresses);
    }
    if (emailCcAdresses!=null && emailCcAdresses.length>0) {
      msg.setRecipients(javax.mail.Message.RecipientType.CC, emailCcAdresses);
    }
    if (emailBccAdresses!=null && emailBccAdresses.length>0) {
      msg.setRecipients(javax.mail.Message.RecipientType.BCC, emailBccAdresses);
    }
    msg.setSubject(emailSubject);
    msg.setSentDate(new java.util.Date());
    
    multipartContent = new MimeMultipart();
  }
  
  private InternetAddress[] makeAddresses(String[] users) throws AddressException {
    InternetAddress[] addresses = new InternetAddress[users.length];
    for (int i=0; i<users.length; i++) {
      addresses[i] = new InternetAddress(users[i]);
    }
    return addresses;
  }
  
  public void addContent(String text) throws MessagingException
  {
    MimeBodyPart mbp1 = new MimeBodyPart();
    mbp1.setText(text);
    multipartContent.addBodyPart(mbp1);
  }
  
  public void addContentHtml(String html_text) throws MessagingException
  {
    MimeBodyPart mbp1 = new MimeBodyPart();
    mbp1.setContent(html_text, "text/html");
    multipartContent.addBodyPart(mbp1);
  }
  
  public void addContentFile(String mime_type, String file_name, File content_file) throws MessagingException, IOException
  {
    MimeBodyPart mbp2 = new MimeBodyPart();
    mbp2.addHeader("Content-Type", mime_type + "; name=\"" + file_name + "\"");
    mbp2.attachFile(content_file);
    multipartContent.addBodyPart(mbp2);
    
  }
  
  public static String quoteHtml (String txt)
  {
    return StringEscapeUtils.escapeHtml4(txt);
  }
  
  public void send () throws MessagingException
  {
    msg.setContent(multipartContent);
    javax.mail.Transport.send(msg);
  }
  
}

