plugins {
    id("java-common")
}

dependencies {
    implementation(project(":leviathan-common"))
    implementation(project(":leviathan-core"))

    implementation(Dependencies.SpringBoot.WEB)
    implementation(Dependencies.Jackson.DATABIND)
	implementation(Dependencies.SpringBoot.DATA_REDIS)

	implementation(platform(Dependencies.Aws.BOM))
	implementation(Dependencies.Aws.SQS)
	implementation(Dependencies.Aws.S3)
	implementation(Dependencies.Aws.ECR)
}
