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
