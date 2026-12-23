// Names <folder with the Kotlin assemblies> <out rd.xml>: what DotKt's runtime looks up by name, so NativeAOT has to keep it. The fields of enums with
// constructor parameters (DotKt 97) and the instances of companions, which serializers are found through (DotKt 98). AotRoots writes the rest.
using System.Security;
using Mono.Cecil;

var assemblies = new List<string>(); int count = 0;
foreach (var path in Directory.GetFiles(args[0], "*.dll").Order())
{
    if (Path.GetFileName(path) is var file && (file.StartsWith("System.") || file.StartsWith("Microsoft.") || file.StartsWith("SQLitePCL"))) continue;
    using var assembly = AssemblyDefinition.ReadAssembly(path);
    var types = new SortedSet<string>(StringComparer.Ordinal);
    foreach (var type in assembly.MainModule.GetTypes())
        foreach (var attribute in type.CustomAttributes)
            if (attribute.AttributeType.Name == "KotlinEnumRuntimeApiAttribute") types.Add(type.FullName);
            else if (attribute.AttributeType.Name == "KotlinCompanionInstanceAttribute" && attribute.ConstructorArguments[0].Value is TypeReference companion) types.Add(companion.GetElementType().FullName);
    foreach (var attribute in assembly.CustomAttributes.Where(a => a.AttributeType.Name == "KotlinAliasedCompanionInstanceAttribute"))
        foreach (var argument in attribute.ConstructorArguments)
            if (argument.Value is TypeReference { Scope: ModuleDefinition } own) types.Add(own.FullName);
    if (types.Count == 0) continue;
    count += types.Count;
    assemblies.Add($"    <Assembly Name=\"{assembly.Name.Name}\">\n" + string.Concat(types.Select(t => $"      <Type Name=\"{SecurityElement.Escape(t.Replace('/', '+'))}\" Dynamic=\"Required All\" />\n")) + "    </Assembly>");
}
File.WriteAllText(args[1], $"<Directives>\n  <Application>\n{string.Join('\n', assemblies)}\n  </Application>\n</Directives>\n");
Console.WriteLine($"{count} types in {assemblies.Count} assemblies");
