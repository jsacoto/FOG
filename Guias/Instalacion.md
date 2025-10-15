# Guia de Instalacion

### Requisitos previos

- Java Development Kit (JDK) 8 o superior.
- IDE ([IDE de Eclipse](https://www.eclipse.org/downloads/) o [IntelliJ IDEA](https://www.jetbrains.com/idea/download/?section=windows))
- Git
- Conexión a Internet

## Paso 1: Instalar Java JDK 

1. Descarga Java JDK desde  https://www.oracle.com/java/technologies/javase-downloads.html

2. Instálalo y configura la variable de entorno JAVA_HOME.
3. Verifica la instalación:

```bash
java --version
```

## Paso 2: Instalar un IDE
1.  Descarga ([IDE de Eclipse](https://www.eclipse.org/downloads/) o [IntelliJ IDEA](https://www.jetbrains.com/idea/download/?section=windows))

2. Si escogiste Eclipse elije Eclipse IDE for Java Developers, caso contrario si elejiste IntelliJ puedes elegir la version de Paga o la gratuita que se encuentra en el link de descarga.

3. Instalalo y ejecutalo.

## Paso 3: Correr iFogSim2
### Eclipse IDE
1. Creamos un Proyecto de Java en el boton "Create a Java project"

![CreateJavaProject](../imagenesGuia/createJavaProject.png)

2. Rellenamos con el nombre del proyecto, ponemos en la version de java 8 y hacemos click en el boton "Finish"

![CreateJavaProjectData](../imagenesGuia/createJavaProjectData.png)

3. Dentro del directorio del proyecto, abrimos una terminal

- Hacemos click derecho y luego hacemos click en "Show in Local Terminal" o con el comando Ctrl+Alt+T

![OpenTerminal](../imagenesGuia/openTerminal.png)

Ahora iniciamos un repositorio Git vacío con el siguiente comando en la terminal creada:

```bash
git init
```

4. Agrega el repositorio Git de iFogSim2 como el remoto de origen.

```bash
git remote add origin https://github.com/Cloudslab/iFogSim
```

5. Realiza un Pull de todos los contenidos que hay en el repositorio y pulsa el boton F5 para refrescar el proyecto.

```bash
git pull origin main
```
6. Incluye los JARs en tu proyecto.

- dirigete a la carpeta jar, selecciona todas los archivos JARs nos dirigimos a "Build Path" y despues click "Add to Build Path"

![Jars](../imagenesGuia/jar.png)

- Ahora hacemos click derecho, no dirigimos a "Build Path" y hacemos click en "Configure Build Path"

![BuildPath](../imagenesGuia/buildPath.png)

- Despues de acceder a la interfaz, comprobamos que en la seccion libraries esten los JARs

![ConfigureBuildPath](../imagenesGuia/librerias.png)

7. Ejecutar una simulacion

- Nos dirigimos a src/org.fog.test.perfeval, abirmos cualquiera de los ejemplos

![Example](../imagenesGuia/example.png)

- Hacemos click en el boton de play indicado en la imagen

![RunExample](../imagenesGuia/runExampleEclipse.png)

- Resultado

![Result](../imagenesGuia/result.png)

### IntelliJ IDEA
1. Clonamos el repositorio de git

```bash
git clone https://github.com/Cloudslab/iFogSim
```

2. Seleccionamos " project from existing resources" de "File", como se puede ver en la imagen

![OpenMenuandCreateaNewProject](../imagenesGuia/createProjectIJ.png)

3. Importamos el projecto creandolo con los modulos existentes

![ImportTheNewProject](../imagenesGuia/importProject.png)

4. Hacemos click en next hasta que finalice la importación

![StepsForImport](../imagenesGuia/nextImportProject.png)

![StepsForImport2](../imagenesGuia/nextNextImport.png)

5. Verificamos que las librerias y los modulos

- Abrimos "Project Structure" que se encuentra en el menu de "File"

![OpenProjectStructure](../imagenesGuia/openProjectStructure.png)

- Nos aseguramos que se encuentre con el Scope en "Compile", si no estan le cambiamos aplicamos y cerramos

![VerifyModules](../imagenesGuia/verifyModules.png)

- Verificamos que las librerias esten en el directorio JARs

![JARsList](../imagenesGuia/JARs.png)

6. Ejecutar una simulacion

- Ve al paquete src/org/fog/test/perfeval

![RunExample](../imagenesGuia/runExample.png)

- Haz click derecho > Run 

![ClickRun](../imagenesGuia/clickRun.png)

- Resultado

![Finished](../imagenesGuia/exampleFinished.png)