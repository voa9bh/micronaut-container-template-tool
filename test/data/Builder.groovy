TestSystem.build {

}

TestProgramSpec testProgramSpec = TestProgramBuilder.build {
  name = "ParallelTest"

  testStep("ts11", BasicTestStep) {
    expectedRunTime(2000)
  }
  testStep("ts12", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts11")
  }
  testStep("ts21", BasicTestStep) {
    expectedRunTime(2000)
  }
  testStep("ts37", BasicTestStep) {
    expectedRunTime(2000)
  }
  testStep("ts23", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts12","ts21")
  }
  testStep("ts13", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts23")
  }
  testStep("ts42", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts23")
  }
  testStep("ts43", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts42")
  }
  testStep("ts12s", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts13","ts43")
  }
  testStep("ts26", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts23")
  }
  testStep("ts33", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts26","ts12s","ts37")
  }
  testStep("ts13s", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts33")
  }
  testStep("ts14", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts13s")
  }
  testStep("ts42s", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts14")
  }
  testStep("ts43s", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts42s")
  }
  testStep("ts24", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts23")
  }
  testStep("ts22", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts24")
  }
  testStep("ts25", BasicTestStep) {
    expectedRunTime(2000)
    dependsOn("ts22")
  }
}