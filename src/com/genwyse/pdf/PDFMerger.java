package com.genwyse.pdf;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import org.apache.log4j.Logger;

import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfAction;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfDestination;
import com.itextpdf.text.pdf.PdfImportedPage;
import com.itextpdf.text.pdf.PdfName;
import com.itextpdf.text.pdf.PdfOutline;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfWriter;

public class PDFMerger {
  private static final Logger logger = Logger.getLogger(PDFMerger.class);

  private PdfWriter writer;
  private Document document;
  
  private int totalPages = 0;
  private int lastPage = 0;
  private String pageFormat = "";
  private int fontSize = 9;
  private BaseFont pageFont = null;
  private boolean mergerOK = false;
  private OutputStream outputStream = null;
  //private File outFile = null;
  private int bookmarkShow = 0;
  private boolean pdfOK = true;
  private String outPath;
  
  public boolean isOpen () { return mergerOK; }
  public boolean isOK () { return pdfOK; }
  
  public PDFMerger (File out_file, int bookmark_show)
  {
    this (out_file, "%d/%d", null, 0, bookmark_show);
  }
  
  public PDFMerger (File out_file, String page_format, String font_path, int font_size, int bookmark_show) {
    try {
      outPath = out_file.getAbsolutePath();
      init (new FileOutputStream(outPath), page_format, font_path, font_size, bookmark_show);
    } catch (FileNotFoundException e) {
      logger.error("Impossible de créer le fichier PDF " + outPath + ": "+e.getMessage());
    }
  }
  
  public PDFMerger (String out_name, OutputStream out_stream, String page_format, String font_path, int font_size, int bookmark_show) {
    outPath = out_name;
    init (out_stream, page_format, font_path, font_size, bookmark_show);
  }
  
  public PDFMerger (String out_name, ByteArrayOutputStream result_bytes, String page_format, String font_path, int font_size, int bookmark_show) {
    outPath = out_name;
    init (result_bytes, page_format, font_path, font_size, bookmark_show);
  }
    
  private void init (OutputStream out_stream, String page_format, String font_path, int font_size, int bookmark_show) {
    document = new Document();
    bookmarkShow = bookmark_show;
    try {
      outputStream = out_stream;
      writer = PdfWriter.getInstance(document, outputStream);
      
      writer.setPdfVersion(PdfWriter.PDF_VERSION_1_4);
      writer.setPDFXConformance(PdfWriter.PDFA1B);
      writer.createXmpMetadata();

      if (bookmarkShow>0) {
        writer.setViewerPreferences(PdfWriter.PageModeUseOutlines);
      }
      document.open();
      
      mergerOK = true;
    } catch (DocumentException e) {
      logger.error("Erreur de la bibliothèque PDF: " + e.getMessage());
    }

    pageFormat = page_format;
    if (font_size!=0) {
      fontSize = fontSize;
    }
    if (pageFormat!=null && !"".equals(pageFormat)) {
      try {
        if (font_path==null) {
          font_path = "c:/windows/fonts/arial.ttf";
        }
        pageFont = BaseFont.createFont(font_path, BaseFont.CP1252, BaseFont.EMBEDDED);
      } catch (DocumentException e) {
        logger.error("Impossible de créer la police pour les numéros de page: "+e.getMessage());
        e.printStackTrace();
      } catch (IOException e) {
        logger.error("Impossible de créer la police pour les numéros de page: "+e.getMessage());
        e.printStackTrace();
      }
    }
  }

  public boolean checkFile (File f)
  {
    String file_path = f.getAbsolutePath();
    try {
      PdfReader in_reader = new PdfReader(file_path);
      return checkFile(in_reader, file_path);
    } catch (IOException e) {
      logger.error("Problème de lecture du fichier "+file_path+":"+e.getMessage());
      return false;
    }
  }
  
  public boolean checkFile (byte [] f, String file_path)
  {
    try {
      PdfReader in_reader = new PdfReader(f);
      return checkFile(in_reader, file_path);
    } catch (IOException e) {
      logger.error("Problème de lecture du fichier "+file_path+":"+e.getMessage());
      return false;
    }
  }
  
  public boolean checkFile (PdfReader in_reader, String file_path)
  {
    totalPages += in_reader.getNumberOfPages();
    in_reader.close();
    return true;
  }
  
  public int getNextPageNumber ()
  {
    return lastPage+1;
  }
  
  public int getTotalPageCount()
  {
    return totalPages;
  }
  
  public boolean add(File f, String bookmark_text)
  {
    PdfReader in_reader;
    try {
      in_reader = new PdfReader(f.getAbsolutePath());
      return add (in_reader, bookmark_text, f.getAbsolutePath());
    } catch (IOException e) {
      logger.error("Erreur dans le traitement du fichier " + f.getAbsolutePath() + ": "+e.getMessage());
      return false;
    }
  }
  
  public boolean add(byte [] f, String bookmark_text, String file_ref)
  {
    PdfReader in_reader;
    try {
      in_reader = new PdfReader(f);
      return add (in_reader, bookmark_text, file_ref);
    } catch (IOException e) {
      logger.error("Erreur dans le traitement du fichier " + file_ref + ": "+e.getMessage());
      return false;
    }
  }

  public boolean add(PdfReader in_reader, String bookmark_text, String file_ref)
  {
    int in_page = 0;
    try {
      PdfContentByte out_content = writer.getDirectContent();
      Document document = out_content.getPdfDocument();
      PdfOutline outline_root = out_content.getRootOutline();

      // Create a new page in the target for each source page.
      
      while (in_page < in_reader.getNumberOfPages()) {
        in_page++;
        PdfImportedPage page = writer.getImportedPage(in_reader, in_page);
        float page_h = page.getHeight();
        float page_w = page.getWidth();
        Rectangle page_size = new Rectangle(page_w, page_h);
        document.setPageSize(page_size);
        document.newPage();
        lastPage++;

        if (in_page==1 && bookmark_text!=null && !"".equals(bookmark_text)) {
          // Marque-page vers le début du chapitre
          PdfAction bookmark_action = PdfAction.gotoLocalPage(lastPage, new PdfDestination(PdfDestination.FIT), writer);
          PdfOutline oline = new PdfOutline(outline_root, bookmark_action, bookmark_text);
          if (bookmarkShow<2) {
            oline.setOpen(false);
          }
        }
        out_content.addTemplate(page, 0, 0);

        // Code for pagination.
        if (pageFont!=null) {
          out_content.beginText();
          out_content.setFontAndSize(pageFont, 9);
          String page_info = String.format(pageFormat, lastPage, totalPages);
          out_content.showTextAligned(PdfContentByte.ALIGN_CENTER, page_info, page_w-30, 8, 0);
          out_content.endText();
        }
      }
      in_reader.close();
    } catch (Exception e) {
      logger.error("Erreur dans le traitement du fichier " + file_ref + ": "+e.getMessage());
      return false;
    }
    return true;
  }

  public boolean close ()
  {
    try {
      outputStream.flush();
      document.close();
      outputStream.close();
      return true;
    } catch (IOException e) {
      logger.error("Erreur dans la production du fichier " + outPath + ": "+e.getMessage());
      return false;
    }

  }
}
