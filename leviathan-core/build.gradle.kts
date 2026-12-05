plugins {
    id("java-common")
}

dependencies {
    implementation(project(":leviathan-common"))
    implementation(Dependencies.SpringBoot.DATA_JPA)
	implementation(Dependencies.Jwt.API)
	implementation(Dependencies.SpringBoot.DATA_REDIS)
	runtimeOnly(Dependencies.Jwt.IMPL)
	runtimeOnly(Dependencies.Jwt.JACKSON)

    runtimeOnly(Dependencies.Database.MYSQL)
    runtimeOnly(Dependencies.Database.H2)
}
