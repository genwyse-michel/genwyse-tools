package com.genwyse.email.test;

import javax.mail.MessagingException;

import com.genwyse.email.Email;
import com.genwyse.email.EmailException;
import com.genwyse.email.EmailServer;

public class TestEmail {
	public static void main(String [] argv) {
	  boolean oldInterface = false;
	  
    EmailServer smtp = new EmailServer("smtpauth.online.net", "25", "vlm@gateaux-a-theme.com", "hello!genwyse", false);
	  if (oldInterface) {
  		try {
  			Email email = smtp.createEmail("michel.reverbel@genwyse.com", "michel.reverbel@genwyse.com", "Test ça et là");
  			email.addContent("RAS");
  			email.send();
  		} catch (MessagingException e) {
  			// TODO Auto-generated catch block
  			e.printStackTrace();
  		}
	  }
	  else {
	    Email email = smtp.createEmail("michel.reverbel@genwyse.com");
	    try {
        email.setSubject("Hé là € Ю", "utf-8");
        email.addTo("michel.reverbel@genwyse.com");
        email.addTextContent("Du texte: Hé là € Ю");
        email.addHtmlContent("<html><body>Du text <b>gras</b> ou <u>souligné</u></body>");
        email.send(null);
      } catch (EmailException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
	  }
	}
}
