# Makefile pour générer les outils avec gcj (exécution en standalone sans interpréteur Java)

export JAVA_SRC_DIR= ../src
export JAVA_JARS_DIR= ./jars
export JAVA_LIB_DIR= ../lib

export OBJ_DIR= build/obj
export CLASS_DIR= build/classes
export BIN_DIR= build/bin
export LIB_DIR= build/lib

export H_DIR= build/include

export JARS=iText-5.0.0 bcprov-jdk14-138 bctsp-jdk14-138 bcmail-jdk14-138 junit-4.4 mail activation crimson itext-hyph-xml jcommon pdf-renderer log4j-1.2.15 javax.jms-1.1 jmxtools-1.2 mx4j commons-logging-1.1.1 bcel-1.3.2 avalon avalon-logkit-1.2 servlet-api-6.0.18


export GCJ_LIBDIR= /usr/lib/gcj-4.5.3-11

export JARS_PATH=$(foreach jar, $(JARS), :$(JAVA_JARS_DIR)/$(jar).jar:)
export JAR_CLASSPATH= $(subst : :,:,$(strip $(JARS_PATH)))

export GCJFLAGS+= --encoding=UTF-8 --classpath="$(LIBGCJ):$(JAVALIBPATH):$(JAR_CLASSPATH):."
export GCJHFLAGS+= --classpath="$(LIBGCJ):$(JAVALIBPATH):."
export CXXFLAGS= -Wall -Wextra -Weffc++ -O2
export LDLIBS= -L$(GCJ_LIBDIR) -lgcj -ljvm -liconv -lz

info:
	@echo JARS=$(JARS)
	@echo JARS_PATH=$(JARS_PATH)
	@echo JAR_CLASSPATH=$(JAR_CLASSPATH)

TOOLPATH=
export VERSUFF=
export CXX= $(TOOLPATH)g++$(VERSUFF)
export GCJ= $(TOOLPATH)gcj$(VERSUFF)
export GCJH= $(TOOLPATH)gcjh$(VERSUFF)
export GJAR= $(TOOLPATH)jar$(VERSUFF)
#export LIBGCJ= /usr/share/java/libgcj$(VERSUFF).jar
export LIBGCJ= 
export AR= ar
export RM= rm
export ARFLAGS= rs
export RMFLAGS= -vf

JAR_OBJS= $(foreach jar, $(JARS), $(OBJ_DIR)/$(jar).o)
JAR_LIBS= $(foreach jar, $(JARS), $(LIB_DIR)/lib$(jar).a)
JAR_LIBS_LD= -L$(LIB_DIR) $(foreach jar, $(JARS), -l$(jar))
JAR_SHLIBS= $(foreach jar, $(JARS), $(LIB_DIR)/lib$(jar).so)
JAR_SHLIBS_LD= -L$(LIB_DIR) $(foreach jar, $(JARS), -l$(jar))


$(CLASS_DIR)/%.class : $(JAVA_SRC_DIR)/%.java
	$(GCJ) $(GCJFLAGS) -C $< -d $(CLASS_DIR)

%.h : %.class
	$(GCJH) $(GCJHFLAGS) $*

# Les jars à compiler peuvent être soit dans le lib du projet java, soit spécifique à la compil gcj: dans jars.
$(OBJ_DIR)/%.o: $(JAVA_JARS_DIR)/%.jar
	mkdir -p $(OBJ_DIR)
	$(GCJ) $(GCJFLAGS) -c $< -o $@

$(OBJ_DIR)/%.o: $(JAVA_LIB_DIR)/%.jar
	mkdir -p $(OBJ_DIR)
	$(GCJ) $(GCJFLAGS) -c $< -o $@

$(OBJ_DIR)/%.o: $(JAVA_SRC_DIR)/%.java
	mkdir -p $(dir $@)
	$(GCJ) -c $(GCJFLAGS)  $< -o $@

jar_libs: $(JAR_LIBS)

$(LIB_DIR)/lib%.a: $(OBJ_DIR)/%.o 
	mkdir -p $(dir $@)
	$(AR) rcs $@ $<
	
$(LIB_DIR)/lib%.so: $(OBJ_DIR)/%.o jar_libs 
	mkdir -p $(dir $@)
	#$(AR) rcs $@ $<
	gcj -shared -findirect-dispatch -fjni -fPIC -Wl,-unresolved-symbols=ignore-all -o $@ $< -lgcj $(JAR_LIBS_LD)
	
#$(OBJ_DIR)/iText-5.0.0.o : $(JAVA_JARS_DIR)/iText-5.0.0.jar
#	$(GCJ) $(GCJFLAGS) -c $(JAVA_JARS_DIR)/iText-5.0.0.jar -o $(OBJ_DIR)/iText.o

PDFMERGER_SRC= com/genwyse/pdf/PDFMerger
PDFMERGER_OBJ= $(foreach src,$(PDFMERGER_SRC),$(OBJ_DIR)/$(src).o)

all: 

JAR_LIBS_REV = $(call reverse, $(JAR_SHLIBS))

info1:
	@echo r = $(JAR_LIBS_REV)
	
reverse = $(if $(1),$(call reverse,$(wordlist 2,$(words $(1)),$(1)))) $(firstword $(1))

pdfmerger: $(BIN_DIR)/pdfmerger.exe

$(BIN_DIR)/pdfmerger.exe: $(PDFMERGER_OBJ) $(call reverse, $(JAR_SHLIBS))
	mkdir -p $(dir $@)
	$(CXX) $(CXXFLAGS) $(PDFMERGER_OBJ) $(JAR_SHLIBS_LD) $(LDLIBS) -o $@
	
