package com.genwyse.email.test;

import java.io.File;
import java.io.IOException;

import javax.mail.MessagingException;

import com.genwyse.email.Email;
import com.genwyse.email.EmailServer;

public class TestEmail {

	/**
	 * @param args
	 */
	public static void main(String[] args) {
		int iarg = 0;
		String smtp_host = args[iarg++];
		String smtp_port = args[iarg++];
		String smtp_user = args[iarg++];
		String smtp_pwd = args[iarg++];
		String smtp_ssl = args[iarg++];

		String email_from = "michel.reverbel@genwyse.com";
		String email_to = "michel.reverbel@genwyse.com";
		String email_subject = "Essai d'email יא";
		EmailServer email_server = new EmailServer (smtp_host, smtp_port, smtp_user, smtp_pwd, "1".equals(smtp_ssl));
		try {
			Email email = email_server.createEmail(email_from, email_to, email_subject);
			email.addContentHtml("<div>Ceci est un essai d'email.</div><img src=\"cid:logo\">");
			email.addContentFileInline("image/jpeg", "logo" , "logo.jpg", new File("build/com/genwyse/email/test/genwyse.jpeg"));
			email.send();
		} catch (MessagingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}


	}

}
