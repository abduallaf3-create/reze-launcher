{
  description = "Reze Launcher for NixOS";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";

  outputs = { self, nixpkgs }:
    let
      system = "x86_64-linux";
      pkgs = import nixpkgs {
        inherit system;
        config.allowUnfree = true;
      };

      reze = pkgs.callPackage ./nix/package.nix { };
    in
    {
      packages.${system} = {
        inherit reze;
        default = reze;
      };

      apps.${system}.default = {
        type = "app";
        program = "${reze}/bin/reze";
      };

      overlays.default = final: prev: {
        reze = final.callPackage ./nix/package.nix { };
      };
    };
}
