#import <Foundation/Foundation.h>
#include <string.h>

// This plug-in is compiled into UnityFramework, keeping all P/Invoke symbols local.
extern "C" const char *PPFUnityTakeEntry(void)
{
    static char value[16];
    NSString *entry=[[NSUserDefaults standardUserDefaults] stringForKey:@"ppf.unity.entry"];
    value[0]=0;
    if(entry) {
        strlcpy(value,entry.UTF8String,sizeof(value));
        [[NSUserDefaults standardUserDefaults] removeObjectForKey:@"ppf.unity.entry"];
    }
    return value;
}

extern "C" void PPFUnityReport(const char *kind,const char *message)
{
    NSString *type=kind?[NSString stringWithUTF8String:kind]:@"stage";
    NSString *detail=message?[NSString stringWithUTF8String:message]:@"";
    NSLog(@"[PrimePro Unity %@] %@",type,detail);
    NSDictionary *event=@{@"kind":type?:@"stage",@"message":detail?:@""};
    dispatch_async(dispatch_get_main_queue(),^{
        [[NSNotificationCenter defaultCenter] postNotificationName:@"PPFUnityRuntimeEvent" object:nil userInfo:event];
    });
}
