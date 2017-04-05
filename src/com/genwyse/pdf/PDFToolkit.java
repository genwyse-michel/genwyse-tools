package com.genwyse.pdf;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.log4j.Logger;

import com.genwyse.tools.Parameter;
import com.genwyse.tools.Parameters;
import com.genwyse.tools.Tool;
import com.genwyse.tools.ToolException;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfAction;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfDestination;
import com.itextpdf.text.pdf.PdfImportedPage;
import com.itextpdf.text.pdf.PdfOutline;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfWriter;

public class PDFToolkit extends Tool {
  private static final Logger logger = Logger.getLogger(PDFToolkit.class);
  
  static class Fragment {
    enum Option { ALL, ODD, EVEN } ;
    enum Rotation { NONE, NORTH, WEST, SOUTH, EAST, RIGHT, LEFT, DOWN }; 
    
    int rank;
    String fileHandle;
    File file;
    int firstPage;
    int lastPage; // -1 pour toutes
    Option option;
    Rotation rotation;

    public Fragment (int file_rank, String handle, String file_path, int start, int end, Option o, Rotation r) {
      rank = file_rank;
      fileHandle = handle;
      file = new File (file_path);
      firstPage = start;
      lastPage = end;
      option = o;
      rotation = r;
    }
  }

  static protected final String propOutput = "output";
  static protected final String propCat = "cat";
  static protected final String propPDFA = "pdf/a";
  static protected final String propBookmarks = "bookmarks";
  static protected final String propBookmarkFormat = "bookmarks-fmt";
  static protected final String propPageFormat = "page-fmt";
  static protected final String propNumbering = "numbering";
  static protected final String propFontSize = "font-size";
  static protected final String propFontPath = "font-path";
  static protected final String propNumberingX = "page-x";
  static protected final String propNumberingY = "page-y";
 
  protected Hashtable<String,String> filesByHandle = new Hashtable<String,String> ();
  protected String [] filesByRank = new String [0];
  
  PdfWriter writer = null;
  int lastPage = 0;
  int totalPages = 0;
  
  // Pour la numérotation
  protected String pageFormat = "";
  protected BaseFont pageFont = null;
  protected int fontSize;
  protected int showBookmarks = 0;

  
	static protected Parameters classParameters = new Parameters (
    Tool.classParameters,
    new Parameter[] {
      new Parameter (propOutput, true, "", "Fichier PDF de sortie", true, 1, "", null),
	    new Parameter (propCat, false, null, "Opération de concaténation", true, -1, "", "([A-Z])?([0-9]+|end)?(-([0-9]+|end)?(even|odd)?([NESWLRD])?)?"),
      new Parameter (propPDFA, false, "false", "Génère si possible du PDF/A", true, 0, "-", null),
      new Parameter (propBookmarks, false, "0", "Génère et affiche les marque-pages à l'ouverture (0=non, 1=volet masqué, 2=volet affiché, 3=dépliés)", true, 1, "-", "[0123]"),
      new Parameter (propPageFormat, false, "Page %d/%d", 
          "Format du numéro de page\n" +
          "       Valeurs possibles pour les paramètres du format (rang, identifiant):\n" +
          "         1 {page}: numéro de page final\n" +
          "         2 {total}: nombre de pages\n" +
          "         3 {file}: fichier d'entrée\n" +
          "         4 {file-page}: numéro de page en entrée\n" +
          "         5 {h}: handle du fichier\n" +
          "         6 {num}: numéro du fragment\n" +
          "       Exemple: Page %d (%{num}d.%{file-page}d) => Page 123 (4.10)"
          , true, 1, "-", null),
      new Parameter (propNumbering, false, "false", "Génère les numéro de page", true, 0, "-", null),
      new Parameter (propFontSize, false, "8", "Taille de la police pour la numérotation", true, 1, "-", "[0-9]*"),
      new Parameter (propFontPath, false, "", "Chemin de la police pour la numérotation", true, 1, "-", null),
      new Parameter (propNumberingX, false, "-30", "Position X de la numérotation (mm)", true, 1, "-", "-?[0-9.]+"),
      new Parameter (propNumberingY, false, "8", "Position Y de la numérotation (mm)", true, 1, "-", "-?[0-9.]+"),
      new Parameter (propBookmarkFormat, false, "%s", "Format du texte des marque-pages", true, 1, "-", null),
	  });
	@Override
	public void execute() throws ToolException {
	  
		// Opération CAT
	  if (properties.containsKey(propCat)) {
	    executeCat ();
	  }
	  
	  
	}
	
	public boolean initialize (String [] args) throws ToolException, IOException {
	  if (!super.initialize(args)) return false;
	  
	  // Initialisation propres
	  
	  // Interprétation des noms de fichiers: avec ou sans handle
	  filesByHandle = new Hashtable<String,String> ();
	  filesByRank = new String [files.size()];
	  
	  int num_file = 0;
	  for (Iterator<String> i=files.iterator(); i.hasNext(); ) {
	    String file = i.next();
	    Pattern pdf_file_pattern = Pattern.compile("(([A-Z])=)?(.*)");
	    Matcher m = pdf_file_pattern.matcher(file);
	    if (m.matches()) {
	      String file_handle = m.group(2);
	      String file_name = m.group(3);
	      if (file_handle!=null) {
	        filesByHandle.put(file_handle, file_name);
	      }
	      filesByRank[num_file++] = file_name;
	    }
	    else {
	      // Le paramètre fichier n'est pas bon
	      return false;
	    }
	  }
	  return true;
	}
	
	public void executeCat () throws ToolException {
	  // Exécute la concaténation de PDF ou de portions de PDF.
	  //  Les noms des PDFS sont pris dans la liste des fichiers. Si un nom commence par
	  //    <A-Z>= il s'agit d'un fichier référençable, la lettre est la référence du fichier.
	  //
	  //  Les portions à concaténer sont dans les valeurs du paramètre "cat". 
	  //  Chaque valeur indique quelle portion du n-ième fichier est à prendre.
	  //    La valeur est de la forme: [réf pdf][page début]-[page fin][option][rotation] où:
	  //      réf pdf: la lettre référençant le fichier
	  //      page début: numéro de la page de début
	  //      page fin: numéro de la page de fin, ou "end" pour la dernière page
	  //      option: "even" (pages paires) ou "odd" (pages impaires)
	  //      rotation: lettre indiquant la rotation à appliquer sur les pages:
	  //        rotation absolues: N: 0, E: 90, S: 180, W: 270
	  //        rotation relatives à la rotation en cours: L:  -90,  R:  +90,  D: +180.
	  
	   // Préparation document de sortie
    String out_path = properties.getProperty(propOutput);
    Document document = new Document();
    
    OutputStream output_stream = null;
    
    
    try {
      File out_file = new File (out_path);
      File out_dir = out_file.getParentFile();
      out_dir.mkdirs();
      output_stream = new FileOutputStream(out_path);
      writer = PdfWriter.getInstance(document, output_stream);
      
      // Pour générer du PDF/A
      if (getBooleanProperty(propPDFA)) {
        writer.setPdfVersion(PdfWriter.PDF_VERSION_1_4);
        writer.setPDFXConformance(PdfWriter.PDFA1B);
        writer.createXmpMetadata();
      }
      
      // Pour afficher les marque-pages
      if (getIntegerProperty(propBookmarks)>1) {
        writer.setViewerPreferences(PdfWriter.PageModeUseOutlines);
      }
      document.open();
      lastPage = 0;
      
      // Prépare la génération des numéros de page
      if (getBooleanProperty (propNumbering)) {
        pageFormat = getProperty(propPageFormat);
        pageFormat = pageFormat.replaceAll("\\{page\\}", "1\\$");
        pageFormat = pageFormat.replaceAll("\\{total\\}", "2\\$");
        pageFormat = pageFormat.replaceAll("\\{file\\}", "3\\$");
        pageFormat = pageFormat.replaceAll("\\{file-page\\}", "4\\$");
        pageFormat = pageFormat.replaceAll("\\{h\\}", "5\\$");
        pageFormat = pageFormat.replaceAll("\\{num\\}", "6\\$");
        
        
        fontSize = getIntegerProperty(propFontSize);
        String font_path = getProperty (propFontPath);
        if (font_path==null || "".equals(font_path)) {
          font_path = "c:/windows/fonts/arial.ttf";
        }
        pageFont = BaseFont.createFont(font_path, BaseFont.CP1252, BaseFont.EMBEDDED);
      }
      
    } catch (DocumentException e) {
      String mess = "Erreur de la bibliothèque PDF: " + e.getMessage();
      logger.error(mess);
      throw new ToolException(mess);
    } catch (FileNotFoundException e) {
      String mess = "Erreur à l'ouverture du fichier de sortie: " + e.getMessage();
      logger.error(mess);
      throw new ToolException(mess);
    } catch (IOException e) {
      String mess = "Impossible de créer la police pour les numéros de page: "+e.getMessage();
      logger.error(mess);
      throw new ToolException(mess);
    }
    
    // Préparation des fragments à copier
    LinkedList<Fragment> fragments = new LinkedList<Fragment> ();
    String cat_value = properties.getProperty(propCat);
    Parameter cat_param = classParameters.get(propCat);
    List<String> cat_options = Parameter.unquoteList(cat_value);
    int num_file = 0;
    for (Iterator<String> i=cat_options.iterator(); i.hasNext();) {
      String cat_option = i.next();
      num_file++;
      Matcher m = cat_param.getMatcher(cat_option);
      if (!m.matches()) {
        // Normalement les valeurs doivent avoir été contrôlées en amont
        String mess = "La propriété "+propCat + " a une valeur imprévue:" + cat_option;
        throw new ToolException (mess);
      }
      logger.debug("Cat: " + cat_option);
      int num_group = 1;
      // "([A-Z])?([0-9]+|end)?(-([0-9]+|end)?(even|odd)?([NESWLRD])?)?"
      String file_handle = m.group(num_group++);
      String start_page = m.group(num_group++);
      String till_information = m.group(num_group++);
      String last_page = m.group(num_group++);
      String val_page_option = m.group(num_group++);
      String val_page_rotation = m.group(num_group++);
      
      String file_path;
      if (file_handle == null) {
        file_handle = "";
        // Prendre le fichier suivant
        file_path = filesByRank[num_file-1];
      }
      else {
        // Prendre le fichier avec ce handle
        file_path = filesByHandle.get(file_handle);
      }
      
      int num_first_page = 1;
      if ("end".equals(start_page)) num_first_page = -1;
      else if (start_page != null && !"".equals(start_page)) num_first_page = Integer.parseInt(start_page);
      
      int num_last_page = -1;
      if (last_page != null && !"".equals(last_page) && !"end".equals(last_page)) num_last_page = Integer.parseInt(last_page);
      else {
        if (till_information==null) {
          // Pas de zone -<page fin>: une seule page à prendre
          num_last_page = num_first_page;
        }
      }
      
      Fragment.Option page_option = Fragment.Option.ALL;
      if ("even".equals(val_page_option)) page_option = Fragment.Option.EVEN;
      else if ("odd".equals(val_page_option)) page_option = Fragment.Option.ODD;
      
      Fragment.Rotation page_rotation = Fragment.Rotation.NONE;
      if (val_page_rotation != null && val_page_rotation.length()>0) {
        switch (val_page_rotation.charAt(0)) {
        case 'N': page_rotation = Fragment.Rotation.NORTH; break;
        case 'E': page_rotation = Fragment.Rotation.EAST; break;
        case 'S': page_rotation = Fragment.Rotation.SOUTH; break;
        case 'W': page_rotation = Fragment.Rotation.WEST; break;
        case 'L': page_rotation = Fragment.Rotation.LEFT; break;
        case 'R': page_rotation = Fragment.Rotation.RIGHT; break;
        case 'D': page_rotation = Fragment.Rotation.DOWN; break;
        }
      }
      
      Fragment f = new Fragment (num_file, file_handle, file_path, num_first_page, num_last_page, page_option, page_rotation);
      fragments.add(f);
      
      logger.debug("Traitement de "+file_path);
    }
    
    // Comptage/vérification du nombre total de pages
    totalPages = 0;
    for (Iterator<Fragment> i = fragments.iterator(); i.hasNext(); ) {
      Fragment f = i.next();
      String file_path = f.file.getAbsolutePath();
      try {
        PdfReader in_reader = new PdfReader(file_path);
        int nb_pages = in_reader.getNumberOfPages();
        if (f.firstPage==-1  || f.lastPage>nb_pages) {
          f.firstPage = nb_pages;
        }
        
        if (f.lastPage==-1 || f.lastPage>nb_pages) {
          f.lastPage = nb_pages;
        }
        in_reader.close();
        
        // Calcul du nombre de pages en tenant compte des paires/impaires et
        // de la possibilité de commencer par la fin
        int page_count = f.lastPage - f.firstPage;
        if (page_count<0) page_count = -page_count;
        page_count++;
        switch (f.option) {
        case ALL: 
          // Ok on prend toutes les pages
          break;
        case ODD:
          if (f.firstPage % 2 == 1) page_count++;
          page_count = page_count / 2;
          break;
        case EVEN:
          if (f.firstPage % 2 == 0) page_count++;
          page_count = page_count / 2;
          break;
        }
        totalPages += page_count;
      } catch (IOException e) {
        String mess = "Erreur en ouvrant le fichier PDF: "+file_path;
        throw new ToolException (mess);
      }
    }
    
    // Fusion des fragments
    String bookmark_format = getProperty(propBookmarkFormat);
    
    for (Iterator<Fragment> i = fragments.iterator(); i.hasNext(); ) {
      Fragment f = i.next();
      String file_path = f.file.getAbsolutePath();
      String bookmark_text = String.format(bookmark_format, f.file.getName());
      try {
        PdfReader in_reader = new PdfReader(file_path);
        add (in_reader, bookmark_text, f);
        in_reader.close();
      } catch (IOException e) {
        String mess = "Erreur en ouvrant le fichier PDF: "+file_path;
        throw new ToolException (mess);
      }
    }
    
    // Fermeture du document résultat
    try {
      output_stream.flush();
      document.close();
      output_stream.close();
    } catch (IOException e) {
      throw new ToolException ("Erreur dans la fermeture du fichier " + out_path + ": "+e.getMessage());
    } catch (Exception e) {
      throw new ToolException ("Erreur dans la fermeture du fichier " + out_path + ": "+e.getMessage());
    }

  }
	  
  public boolean add(PdfReader in_reader, String bookmark_text, Fragment f)
  {
    int in_page = f.firstPage;
    boolean do_bookmark = (bookmark_text!=null && !"".equals(bookmark_text)); 
    int delta_page = 1;
    if (f.firstPage > f.lastPage) {
      // Sortie inverse
      delta_page = -1;
    }
    switch (f.option) {
    case ODD:
      if (in_page % 2 == 0) in_page += delta_page;
      delta_page += delta_page;
      break;
    case EVEN:
      if (in_page % 2 == 1) in_page += delta_page;
      delta_page += delta_page;
      break;
    case ALL:
      break;
    }

    in_page -= delta_page;
    try {
      PdfContentByte out_content = writer.getDirectContent();
      Document document = out_content.getPdfDocument();
      PdfOutline outline_root = out_content.getRootOutline();
      float page_number_x = getFloatProperty(propNumberingX);
      float page_number_y = getFloatProperty(propNumberingY);
      float pdf_unit = (float) 25.4 / 72; // Mesures en 1/72 inch

      // Create a new page in the target for each source page.
      
      while ((delta_page>0 && (in_page+delta_page) <= f.lastPage) || (delta_page<0 && (in_page+delta_page) >= f.lastPage)) {
        in_page += delta_page;
        PdfImportedPage page = writer.getImportedPage(in_reader, in_page);
        float page_h = page.getHeight();
        float page_w = page.getWidth();
        Rectangle page_size = new Rectangle(page_w, page_h);
        document.setPageSize(page_size);
        document.newPage();
        lastPage++;

        if (do_bookmark) {
          // Marque-page vers le début du fichier
          do_bookmark = false;
          PdfAction bookmark_action = PdfAction.gotoLocalPage(lastPage, new PdfDestination(PdfDestination.FIT), writer);
          PdfOutline oline = new PdfOutline(outline_root, bookmark_action, bookmark_text);
          if (getIntegerProperty(propBookmarks)<3) {
            oline.setOpen(false);
          }
        }
        out_content.addTemplate(page, 0, 0);

        // Code for pagination.
        if (pageFont!=null) {
          out_content.beginText();
          out_content.setFontAndSize(pageFont, 9);
          
          // Calcul de texte du numéro de page
          //   1 ${page}: numéro de page final\n" +
          //   2 ${total}: nombre de pages\n" +
          //   3 ${file}: fichier d'entrée\n" +
          //   4 ${file-page}: numéro de page en entrée\n" +
          //   5 ${h}: handle du fichier"
          //   6 ${num}: numéro de fichier
          

          String page_info = String.format(pageFormat, lastPage, totalPages, f.file.getName(), in_page, f.fileHandle, f.rank);
          int text_align = PdfContentByte.ALIGN_LEFT;
          float pos_x = page_number_x / pdf_unit;
          if (pos_x < 0) {
            pos_x = page_w + pos_x;
            text_align = PdfContentByte.ALIGN_RIGHT;
          }
          float pos_y = page_number_y / pdf_unit;
          if (pos_y < 0) pos_y = page_h + pos_y;
          out_content.showTextAligned(text_align, page_info, pos_x, pos_y, 0);
          out_content.endText();
        }
      }
      in_reader.close();
    } catch (Exception e) {
      logger.error("Erreur dans le traitement du fichier " + f.file.getName() + ": "+e.getMessage());
      return false;
    }
    return true;
  }
	
	/*
	 * Traitements sur les PDF en ligne de commande.
	 * 
	 * Historique: la commande pdftk permet de lancer des traitements divers sur des fichiers PDF. De nombreuses options
	 * sont disponibles, cependant elle ne gère pas le standard PDF/A en sortie.
	 * L'utilitaire pdftk est basé sur une ancienne version de iText qui ne gère pas le PDF/A. Cette bibliothèque est
	 * compilée en code natif avec gcj. La fonction principale est écrite en C++ et son codage est très peu lisible. 
	 * NB: La version à jour de iText pose des problèmes d'édition de liens avec gcj.
	 * 
	 */
  public static void main(String[] args) {
    try {
      main (PDFToolkit.class, PDFToolkit.classParameters, args);
    } catch (ToolException e) {
      // TODO Auto-generated catch block
      logger.fatal(e.getMessage());
    }
  }
	
}
