# Run on the macOS runner after restoring the Windows-generated Unity export.
require 'xcodeproj'
require 'pathname'

root = Pathname.new(__dir__).parent.realpath
unity_root = root.join('build/unity-ios')
unity = Xcodeproj::Project.open(unity_root.join('Unity-iPhone.xcodeproj'))
framework = unity.targets.find { |t| t.name == 'UnityFramework' }
raise 'UnityFramework target missing' unless framework
data = unity.main_group.files.find { |f| f.path == 'Data' } || unity.main_group.new_file('Data')
data.last_known_file_type = 'folder'
unity.targets.each do |target|
  next if target == framework
  target.resources_build_phase.files.select { |f| f.file_ref == data }.each(&:remove_from_project)
end
framework.resources_build_phase.add_file_reference(data, true)
framework.build_configurations.each do |config|
  config.build_settings['PRODUCT_BUNDLE_IDENTIFIER'] = 'com.unity3d.framework'
  config.build_settings['IPHONEOS_DEPLOYMENT_TARGET'] = '16.0'
  config.build_settings['SKIP_INSTALL'] = 'YES'
  config.build_settings['CODE_SIGNING_ALLOWED'] = 'NO'
end
unity.save

native = Xcodeproj::Project.open(root.join('ios/PrimeProFast/PrimeProFast.xcodeproj'))
app = native.targets.find { |t| t.name == 'PrimeProFast' }
raise 'PrimeProFast app target missing' unless app
group = native.main_group.find_subpath('PrimeProFast/Native', false)
raise 'Native source group missing' unless group
%w[PPFUnityHost.h PPFUnityHost.mm].each do |file|
  ref = group.files.find { |f| f.path == file } || group.new_file(file)
  app.source_build_phase.add_file_reference(ref, true) if file.end_with?('.mm')
end
path = '../../build/unityframework/UnityFramework.framework'
ref = native.files.find { |f| f.path == path } || native.frameworks_group.new_file(path)
ref.source_tree = 'SOURCE_ROOT'
ref.last_known_file_type = 'wrapper.framework'
app.frameworks_build_phase.add_file_reference(ref, true)
embed = app.copy_files_build_phases.find { |p| p.name == 'Embed UnityFramework' } || app.new_copy_files_build_phase('Embed UnityFramework')
embed.dst_subfolder_spec = '10'
build_file = embed.add_file_reference(ref, true)
build_file.settings = { 'ATTRIBUTES' => %w[CodeSignOnCopy RemoveHeadersOnCopy] }
app.build_configurations.each do |config|
  search = config.build_settings['FRAMEWORK_SEARCH_PATHS']
  search = search.is_a?(Array) ? search : [search || '$(inherited)']
  search << '$(PROJECT_DIR)/../../build/unityframework'
  config.build_settings['FRAMEWORK_SEARCH_PATHS'] = search.uniq
end
native.save
puts 'UnityFramework resources, native bridge, link and embed phases configured.'
