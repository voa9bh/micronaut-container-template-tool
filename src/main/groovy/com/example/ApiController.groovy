package com.example

import bosch.bh.cnt.templatetool.ContainerTemplateTool
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Produces
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpHeaders
import io.micronaut.context.annotation.Value

import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@Controller("/api")
class ApiController {

  @Value('${template.storage.path}')
  File templateStorage

  @Get("/templates")
  @Produces(MediaType.APPLICATION_JSON)
  List getTemplates() {
    List templates = []

    templateStorage.listFiles().each { file ->
      if (file.isFile() && file.name.endsWith(".zip")) {
        Tuple2<String, String> projectInfo = ContainerTemplateTool.getProjectInfo(file)
        templates << [name: projectInfo.v1, filename: file.name, path: file.absolutePath , description: projectInfo.v2]
      }
    }

    return templates
  }

  @Get("/requiredParams")
  @Produces(MediaType.APPLICATION_JSON)
  Map getRequiredParams(String filename) {
    ConfigObject configObject = ContainerTemplateTool.getRequiredParams(new File(filename))

    return configObject as Map
  }

  @Get("/processTemplates")
  @Produces(MediaType.APPLICATION_ZIP)
  HttpResponse<byte[]> processTemplates(String sourceFile, String params) {
    File source = new File(templateStorage,sourceFile)
    File workDir = File.createTempDir(source.name, "-workdir")

    Map<String,String> paramsMap = Eval.me(params) as Map<String, String>

    String projectName = paramsMap.get("projectName", "new-project")

    File target = new File(workDir, projectName)

    ContainerTemplateTool containerTemplateTool = new ContainerTemplateTool(source, target, params)

    int errorCode = containerTemplateTool.call()

    if(errorCode == 0) {
      File zipFile = zipDirectory(target, projectName)
      byte[] fileBytes = zipFile.bytes

      return HttpResponse.ok(fileBytes)
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"${projectName}.zip\"")
        .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_ZIP)
    } else {
      throw new RuntimeException("Error processing templates, error code: $errorCode")
    }
  }

   private File zipDirectory(File directory, String fileName) {
     File zipFile = new File(directory.parentFile, "${fileName}.zip")

     ZipOutputStream zipOutputStream = new ZipOutputStream(new FileOutputStream(zipFile))

     directory.eachFileRecurse { file ->
       if (file.isFile()) {
         String relativePath = directory.toURI().relativize(file.toURI()).getPath()
         // Wrap all files in a directory named after the fileName
         String zipEntryPath = "${fileName}/${relativePath}"
         zipOutputStream.putNextEntry(new ZipEntry(zipEntryPath))

         file.withInputStream { inputStream ->
           inputStream.transferTo(zipOutputStream)
         }

         zipOutputStream.closeEntry()
       }
     }

     zipOutputStream.close()

     return zipFile
   }
}
