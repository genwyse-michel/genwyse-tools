package com.genwyse.email;

import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.LinkedList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.mail.MessagingException;
import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.internet.MimeUtility;

import org.apache.commons.lang3.StringEscapeUtils;

public class Email {
  // Remarque: la création d'un message (MimeMessage) nécessite d'avoir une session.
  private MimeMessage msg;
  private String emailFrom;
  private List<String> toReceivers = new LinkedList<String>();
  private List<String> ccReceivers = new LinkedList<String>();
  private List<String> bccReceivers = new LinkedList<String>();
  
  //private InternetAddress[] emailToAddresses = null;
  //private InternetAddress[] emailCcAdresses = null;
  //private InternetAddress[] emailBccAdresses = null;
  private String emailSubject;
  javax.mail.Multipart multipartContent;
  private Pattern mailToPattern = Pattern.compile("(.*)\\s+(<[^>]+>)");

  // Nouvelle interface
  public Email (EmailServer server, String fromUser) {
	  msg = new MimeMessage(server.getSMTPSession());
	  emailFrom = fromUser;
    multipartContent = new MimeMultipart();
  }
  
  private String encodeRecipient(String user) {
    // Le nom personnel du destinataire doit être encodé MIME RFC 2047
    Matcher m = mailToPattern.matcher(user);
    if (m.matches()) {
      String userName = m.group(1);
      String address = m.group(2);
      try {
        
        userName = MimeUtility.encodeText(userName);
        user = userName + " " + address;
      } catch (UnsupportedEncodingException e) {
        e.printStackTrace();
      }
    }
    return user;
  }
  
  public void addTo(String user) {
    user = encodeRecipient(user);
    toReceivers.add(user);
  }
  public void addTo(String[] users) {
    for (String user: users) {
      addTo(user);
    }
  }
  
  public void addCc(String user) {
    user = encodeRecipient(user);
    ccReceivers.add(user);
  }
  public void addCc(String[] users) {
    for (String user: users) {
      addCc(user);
    }
  }
  
  public void addBcc(String user) {
    user = encodeRecipient(user);
    bccReceivers.add(user);
  }
  public void addBcc(String[] users) {
    for (String user: users) {
      addBcc(user);
    }
  }
  
  public void setSubject(String subject) throws EmailException {
    try {
      msg.setSubject(subject, "utf-8");
    } catch (MessagingException e) {
      throw new EmailException(e);
    }
  }
  
  public void setSubject(String subject, String subjectEncoding) throws EmailException {
    try {
      msg.setSubject(subject, subjectEncoding);
    } catch (MessagingException e) {
      throw new EmailException(e);
    }
  }

  public void addTextContent(String text) throws EmailException 
  {
    MimeBodyPart mbp1 = new MimeBodyPart();
    try {
      mbp1.setText(text, "utf-8");
      multipartContent.addBodyPart(mbp1);
    } catch (MessagingException e) {
      throw new EmailException(e);
    }
  }
  
  public void addTextContent(String text, String encoding) throws EmailException 
  {
    MimeBodyPart mbp1 = new MimeBodyPart();
    try {
      mbp1.setText(text, encoding);
      multipartContent.addBodyPart(mbp1);
    } catch (MessagingException e) {
      throw new EmailException(e);
    }
  }
  
  public void addHtmlContent(String html_text) throws EmailException 
  {
    try {
      MimeBodyPart mbp1 = new MimeBodyPart();
      mbp1.setContent(html_text, "text/html; charset=\"utf-8\"");
      multipartContent.addBodyPart(mbp1);
    } catch (MessagingException e) {
      throw new EmailException(e);
    }
  }
  
  public void addHtmlContent(String html_text, String encoding) throws EmailException 
  {
    try {
      MimeBodyPart mbp1 = new MimeBodyPart();
      mbp1.setContent(html_text, "text/html; charset=\""+encoding+"\"");
      multipartContent.addBodyPart(mbp1);
    } catch (MessagingException e) {
      throw new EmailException(e);
    }
  }
  
  public void addFileContent(String mime_type, String file_name, File content_file) throws EmailException 
  {
    try {
      MimeBodyPart mbp2 = new MimeBodyPart();
      mbp2.addHeader("Content-Type", mime_type + "; name=\"" + file_name + "\"");
      mbp2.attachFile(content_file);
      multipartContent.addBodyPart(mbp2);
    } catch (MessagingException e) {
      throw new EmailException(e);
    } catch (IOException e) {
      throw new EmailException(e);
    }
  }

  public void addFileContent(String mime_type, String file_name, File content_file, String encoding) throws EmailException 
  {
    try {
      MimeBodyPart mbp2 = new MimeBodyPart();
      mbp2.addHeader("Content-Type", mime_type + "; name=\"" + file_name + "\"; charset=\""+encoding+"\"");
      mbp2.attachFile(content_file);
      multipartContent.addBodyPart(mbp2);
    } catch (MessagingException e) {
      throw new EmailException(e);
    } catch (IOException e) {
      throw new EmailException(e);
    }
  }

  private InternetAddress[] makeAddresses(List<String> users) throws AddressException {
    InternetAddress[] addresses = new InternetAddress[users.size()];
    int i = 0;
    for (String user: users) {
      addresses[i++] = new InternetAddress(user);
    }
    return addresses;
  }
  

  public void send (String [] toAddresses) throws EmailException 
  {
    try {
      if (toAddresses!=null) {
        addTo(toAddresses);
      }
      // Préparation du message
      msg.setFrom(new InternetAddress(emailFrom));
      if (toReceivers.size()>0) {
        InternetAddress[] emailToAddresses = makeAddresses(toReceivers);
        msg.setRecipients(javax.mail.Message.RecipientType.TO, emailToAddresses);
      }
      if (ccReceivers.size()>0) {
        InternetAddress[] emailCcAdresses = makeAddresses(ccReceivers);
        msg.setRecipients(javax.mail.Message.RecipientType.CC, emailCcAdresses);
      }
      if (bccReceivers.size()>0) {
        InternetAddress[] emailBccAdresses = makeAddresses(bccReceivers);
        msg.setRecipients(javax.mail.Message.RecipientType.BCC, emailBccAdresses);
      }

      msg.setSentDate(new java.util.Date());
      
      // Envoi
      msg.setContent(multipartContent);
      javax.mail.Transport.send(msg);
    } catch (MessagingException e) {
      throw new EmailException(e);
    }
  }

  // Ancienne interface
  @Deprecated
  public Email (javax.mail.Session session, String from_user, String to_user, String email_subject) throws MessagingException {
    this(session, from_user, new String[]{to_user}, email_subject);
  }
  
  @Deprecated
  public Email (javax.mail.Session session, String from_user, String[] to_users, String email_subject) throws MessagingException {
    this(session, from_user, to_users, null, null, email_subject);
  }
  
  @Deprecated
  public Email (javax.mail.Session session, String from_user, String[] to_users, String[] cc_users, String[] bcc_users, String email_subject) throws MessagingException {

    msg = new MimeMessage(session);
    emailFrom = from_user;
    emailSubject = email_subject;
    
    msg.setFrom(new InternetAddress(emailFrom));
    
    if (to_users!=null && to_users.length>0) {
      InternetAddress[] emailToAddresses = makeAddresses(to_users);
      msg.setRecipients(javax.mail.Message.RecipientType.TO, emailToAddresses);
    }
    if (cc_users!=null && cc_users.length>0) {
      InternetAddress[] emailCcAdresses = makeAddresses(cc_users);
      msg.setRecipients(javax.mail.Message.RecipientType.CC, emailCcAdresses);
    }
    if (bcc_users!=null && bcc_users.length>0) {
      InternetAddress[] emailBccAdresses = makeAddresses(bcc_users);
      msg.setRecipients(javax.mail.Message.RecipientType.BCC, emailBccAdresses);
    }
    msg.setSubject(emailSubject /*, emailSubjectEncoding*/);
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
  
  @Deprecated
  public void addContent(String text) throws MessagingException
  {
    MimeBodyPart mbp1 = new MimeBodyPart();
    mbp1.setText(text);
    multipartContent.addBodyPart(mbp1);
  }
  
  @Deprecated
  public void addContentHtml(String html_text) throws MessagingException
  {
    MimeBodyPart mbp1 = new MimeBodyPart();
    mbp1.setContent(html_text, "text/html");
    multipartContent.addBodyPart(mbp1);
  }
  
  @Deprecated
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
  
  @Deprecated
  public void send () throws MessagingException
  {
    msg.setContent(multipartContent);
    javax.mail.Transport.send(msg);
  }
  
}

