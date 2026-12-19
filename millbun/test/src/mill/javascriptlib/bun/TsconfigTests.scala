package mill.javascriptlib.bun

import utest.*

object TsconfigTests extends TestSuite:
  // The shape upstream Mill's TypeScriptModule generates (copied from a real compile.dest).
  private def upstream = ujson.read(
    """{"compilerOptions":{"declarationDir":"declarations","esModuleInterop":true,"declaration":true,
      |"emitDeclarationOnly":true,"paths":{"@generated/*":["generatedSources/*"],
      |"app/*":["src/*","declarations/*"],"@app/resources/*":["resources/*"]},"baseUrl":".",
      |"skipLibCheck":true,"rootDir":".","typeRoots":["node_modules/@types","declarations"]},
      |"files":["src/main.ts"]}""".stripMargin
  )

  val tests = Tests:
    test("drops baseUrl and makes paths and typeRoots relative"):
      val opts = BunTypeScriptModule.modernizeTsconfigJson(upstream)("compilerOptions").obj
      assert(!opts.contains("baseUrl"))
      assert(opts("paths")("app/*").arr.map(_.str).toSeq == Seq("./src/*", "./declarations/*"))
      assert(opts("paths")("@generated/*").arr.map(_.str).toSeq == Seq("./generatedSources/*"))
      assert(opts("typeRoots").arr.map(_.str).toSeq == Seq("./node_modules/@types", "./declarations"))
      // Everything else is untouched.
      assert(opts("rootDir").str == ".")
      assert(opts("declarationDir").str == "declarations")

    test("leaves already-relative and absolute targets alone"):
      val json = ujson.Obj(
        "compilerOptions" -> ujson.Obj(
          "baseUrl" -> "./",
          "paths" -> ujson.Obj("x/*" -> ujson.Arr("./a/*", "../b/*", "/abs/*", "C:/win/*"))
        )
      )
      val paths = BunTypeScriptModule.modernizeTsconfigJson(json)("compilerOptions")("paths")
      assert(paths("x/*").arr.map(_.str).toSeq == Seq("./a/*", "../b/*", "/abs/*", "C:/win/*"))

    test("a non-default baseUrl is left untouched"):
      val json = ujson.Obj(
        "compilerOptions" -> ujson.Obj("baseUrl" -> "src", "paths" -> ujson.Obj("x/*" -> ujson.Arr("lib/*")))
      )
      val opts = BunTypeScriptModule.modernizeTsconfigJson(json)("compilerOptions").obj
      assert(opts("baseUrl").str == "src")
      assert(opts("paths")("x/*").arr.map(_.str).toSeq == Seq("lib/*"))

    test("declared @types packages become the types list"):
      assert(
        BunTypeScriptModule.ambientTypes(Seq("hono", "@types/node", "@types/bun", "@types/node")) ==
          Seq("bun", "node")
      )
      val opts =
        BunTypeScriptModule.modernizeTsconfigJson(upstream, Seq("bun"))("compilerOptions").obj
      assert(opts("types").arr.map(_.str).toSeq == Seq("bun"))

    test("a user-set types list wins"):
      val json = ujson.Obj("compilerOptions" -> ujson.Obj("types" -> ujson.Arr("node")))
      val opts = BunTypeScriptModule.modernizeTsconfigJson(json, Seq("bun"))("compilerOptions").obj
      assert(opts("types").arr.map(_.str).toSeq == Seq("node"))

    test("a tsconfig without compilerOptions is unchanged"):
      val json = ujson.Obj("files" -> ujson.Arr("a.ts"))
      assert(BunTypeScriptModule.modernizeTsconfigJson(json) == ujson.Obj("files" -> ujson.Arr("a.ts")))
