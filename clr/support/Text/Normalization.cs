using System.Text;
namespace Metro;
public static class Normalization
{
    public static string Compose(string value) => value.Normalize(NormalizationForm.FormC);
    public static string Decompose(string value) => value.Normalize(NormalizationForm.FormD);
}
