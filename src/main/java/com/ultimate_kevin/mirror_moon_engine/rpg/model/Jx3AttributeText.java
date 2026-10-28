package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** The bounded arithmetic/text grammar in the original attribute.txt; never evaluates Lua. */
public final class Jx3AttributeText {
    public record Fragment(String text,int fontScheme) {}
    private static final Pattern TEXT=Pattern.compile("<text>text=\"((?:\\\\.|[^\"\\\\])*)\"\\s+font=([0-9]{1,4})\\s*</text>", Pattern.CASE_INSENSITIVE);
    private static final Pattern EXPRESSION=Pattern.compile("\\{([^{}]{1,512})}");
    private static final Pattern CONDITION=Pattern.compile("^(.+?)(<=|>=|=|<|>)(.+)$");
    private Jx3AttributeText() {}

    public static List<Fragment> format(String template,double... values) {
        if(template==null||template.length()>8192||values.length>8)throw new IllegalArgumentException("Invalid original attribute template");
        for(double value:values)if(!Double.isFinite(value)||Math.abs(value)>1e12)throw new IllegalArgumentException("Invalid original attribute parameter");
        var result=new ArrayList<Fragment>();var matcher=TEXT.matcher(template);int end=0;
        while(matcher.find()){
            if(!template.substring(end,matcher.start()).isBlank()||result.size()>=32)throw new IllegalArgumentException("Unsupported original attribute markup");
            var body=matcher.group(1);var expression=EXPRESSION.matcher(body);var text=new StringBuilder();int cursor=0;
            while(expression.find()){
                text.append(body,cursor,expression.start()).append(expand(expression.group(1),values));cursor=expression.end();
            }
            text.append(body.substring(cursor));
            if(text.indexOf("{")>=0||text.indexOf("}")>=0)throw new IllegalArgumentException("Malformed original attribute expression");
            result.add(new Fragment(text.toString(),Integer.parseInt(matcher.group(2))));end=matcher.end();
        }
        if(!template.substring(end).isBlank())throw new IllegalArgumentException("Unsupported original attribute markup");
        return List.copyOf(result);
    }

    private static String expand(String expression,double[] values) {
        int question=expression.indexOf('?');
        if(question>=0){
            int colon=expression.indexOf(':',question+1);
            if(colon<0||expression.indexOf('?',question+1)>=0||expression.indexOf(':',colon+1)>=0)throw new IllegalArgumentException("Malformed original conditional");
            var condition=CONDITION.matcher(expression.substring(0,question));
            if(!condition.matches())throw new IllegalArgumentException("Invalid original comparison");
            double a=number(condition.group(1),values),b=number(condition.group(3),values);
            boolean yes=switch(condition.group(2)){case "="->a==b;case "<"->a<b;case ">"->a>b;case "<="->a<=b;case ">="->a>=b;default->false;};
            expression=yes?expression.substring(question+1,colon):expression.substring(colon+1);
        }
        var output=new StringBuilder();
        for(String part:expression.split("~",-1)){
            if(part.isEmpty())continue;
            if(part.charAt(0)=='\\'){
                if(part.length()!=2||"-%".indexOf(part.charAt(1))<0)throw new IllegalArgumentException("Invalid original text escape");
                output.append(part.charAt(1));
            }else if(part.codePoints().allMatch(c->Character.UnicodeScript.of(c)==Character.UnicodeScript.HAN))output.append(part);
            else{
                int hash=part.indexOf('#'),precision=-1;
                if(hash>=0){
                    if(hash!=part.length()-2||part.charAt(hash+1)<'0'||part.charAt(hash+1)>'8')throw new IllegalArgumentException("Invalid original decimal precision");
                    precision=part.charAt(hash+1)-'0';part=part.substring(0,hash);
                }
                var value=BigDecimal.valueOf(number(part,values));
                output.append(precision<0?value.stripTrailingZeros().toPlainString():value.setScale(precision,RoundingMode.HALF_UP).toPlainString());
            }
        }
        return output.toString();
    }

    private static double number(String text,double[] values){var parser=new Arithmetic(text,values);double value=parser.sum();if(parser.at!=text.length()||!Double.isFinite(value)||Math.abs(value)>1e15)throw new IllegalArgumentException("Invalid original arithmetic");return value;}
    private static final class Arithmetic {
        final String text;final double[] values;int at,depth;
        Arithmetic(String text,double[] values){this.text=text;this.values=values;}
        boolean take(char c){if(at<text.length()&&text.charAt(at)==c){at++;return true;}return false;}
        double sum(){double value=product();while(at<text.length()&&(text.charAt(at)=='+'||text.charAt(at)=='-'))value=take('+')?value+product():subtract(value);return value;}
        double subtract(double value){at++;return value-product();}
        double product(){double value=atom();while(at<text.length()&&(text.charAt(at)=='*'||text.charAt(at)=='/'))value=take('*')?value*atom():divide(value);return value;}
        double divide(double value){at++;double divisor=atom();if(divisor==0)throw new IllegalArgumentException("Zero original attribute divisor");return value/divisor;}
        double atom(){
            if(++depth>32)throw new IllegalArgumentException("Original attribute expression too deep");
            try{
                if(take('-'))return -atom();if(take('+'))return atom();
                if(take('(')){double value=sum();if(!take(')'))throw new IllegalArgumentException("Unclosed original arithmetic");return value;}
                if(take('D')){int start=at;while(at<text.length()&&Character.isDigit(text.charAt(at)))at++;if(start==at||at-start>1)throw new IllegalArgumentException("Invalid original parameter");int index=text.charAt(start)-'0';if(index>=values.length)throw new IllegalArgumentException("Missing original parameter");return values[index];}
                int start=at;while(at<text.length()&&(text.charAt(at)>='0'&&text.charAt(at)<='9'||text.charAt(at)=='.'))at++;
                if(start==at)throw new IllegalArgumentException("Unsupported original arithmetic token");return Double.parseDouble(text.substring(start,at));
            }finally{depth--;}
        }
    }
}
