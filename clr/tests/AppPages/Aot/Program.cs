// PRINT_NULLS=1 names the place of every null reference when it happens: Compose throws the exception again, which loses the stack.
if (Environment.GetEnvironmentVariable("PRINT_NULLS") != null)
    AppDomain.CurrentDomain.FirstChanceException += (_, e) => { if (e.Exception is NullReferenceException or InvalidCastException or InvalidOperationException or MissingMemberException or NotSupportedException) Console.WriteLine("FIRST " + e.Exception.GetType().Name + "\n" + Environment.StackTrace); };
apppages.MainKt.Main(args);
