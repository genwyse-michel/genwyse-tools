package com.genwyse.email;

import java.io.File;
import java.io.IOException;

import javax.mail.MessagingException;
import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.internet.MimeUtility;

import org.apache.commons.lang3.StringEscapeUtils;

public class Email {
  private MimeMessage msg;
  private String emailFrom;
  private InternetAddress[] emailToAddresses;
  private String emailSubject;
  javax.mail.Multipart multipartContent;

  
  public Email (javax.mail.Session session, String from_user, String to_user, String email_subject) throws MessagingException {
    this(session, from_user, new String[]{to_user}, email_subject);
  }
  
  public Email (javax.mail.Session session, String from_user, String[] to_users, String email_subject) throws MessagingException {

    msg = new MimeMessage(session);
    emailFrom = from_user;
    emailToAddresses = new InternetAddress[to_users.length];
    for (int i=0; i<to_users.length; i++) {
      emailToAddresses[i] = new InternetAddress(to_users[i]);
    }
    emailSubject = email_subject;
    
    
    msg.setFrom(new InternetAddress(emailFrom));
    msg.setRecipients(javax.mail.Message.RecipientType.TO, emailToAddresses);
    msg.setSubject(emailSubject, "utf-8");
    msg.setSentDate(new java.util.Date());
    
    multipartContent = new MimeMultipart();
  }
  
  public void addContent(String text) throws MessagingException
  {
    MimeBodyPart mbp1 = new MimeBodyPart();
    mbp1.addHeader("Content-Transfer-Encoding", "8bit");
    mbp1.setText(text);
    multipartContent.addBodyPart(mbp1);
  }
  
  public void addContentHtml(String html_text) throws MessagingException
  {
    MimeBodyPart mbp1 = new MimeBodyPart();
    
    mbp1.addHeader("Content-Transfer-Encoding", "8bit");
    mbp1.setContent(html_text, "text/html; charset=utf-8");
    multipartContent.addBodyPart(mbp1);
  }
  
  public void addContentFile(String mime_type, String file_name, File content_file) throws MessagingException, IOException
  {
	  addContentFile(mime_type, null, file_name, content_file);
  }
  
  public void addContentFileInline(String mime_type, String content_id, String file_name, File content_file) throws MessagingException, IOException
  {
	  String enc_filename = MimeUtility.encodeText(file_name);
	  addContentFile(mime_type, new String [] { 
			  "Content-Disposition: inline; filename=\"" + enc_filename +"\"",
			  "Content-ID: <" + content_id + ">"
	  	}, file_name, content_file);
  }
  
  public void addContentFile(String mime_type, String [] headers, String file_name, File content_file) throws MessagingException, IOException
  {
    MimeBodyPart mbp2 = new MimeBodyPart();
    String enc_filename = MimeUtility.encodeText(file_name);
    if (headers!=null) {
    	for (String h: headers) {
			mbp2.addHeaderLine(h);
    	}
    }
    mbp2.attachFile(content_file);
    mbp2.setHeader("Content-Type", mime_type + "; name=\"" + enc_filename + "\"");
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

